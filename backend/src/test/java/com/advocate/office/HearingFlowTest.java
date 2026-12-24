package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** End-to-end business rules from docs/01-mvp-scope.md around hearing updates. */
class HearingFlowTest extends AbstractApiTest {

    private String diaryJson(LocalDate date) throws Exception {
        return getJson("/api/v1/diary?date=" + date, adminToken).getResponse().getContentAsString();
    }

    private String pendingJson() throws Exception {
        return getJson("/api/v1/diary/pending-updates", adminToken).getResponse().getContentAsString();
    }

    private String awaitingJson() throws Exception {
        return getJson("/api/v1/diary/awaiting-next-date", adminToken).getResponse().getContentAsString();
    }

    private UUID hearingIdOn(LocalDate date, UUID caseId) throws Exception {
        var items = objectMapper.readTree(diaryJson(date)).get("items");
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            if (caseId.toString().equals(item.get("caseId").asText())) {
                return UUID.fromString(item.get("hearingId").asText());
            }
        }
        return null;
    }

    @Test
    void proceedingsAppendHistoryMoveCaseToNextDiaryDateAndKeepOriginalSlot() throws Exception {
        UUID courtId = createCourt("Proceedings Flow Court");
        LocalDate original = LocalDate.now().plusDays(1);
        LocalDate next = LocalDate.now().plusDays(3);
        UUID caseId = createCase(adminToken, courtId, original, advocateUserId);

        Map<String, Object> proceedings = new HashMap<>();
        proceedings.put("attendedAdvocateId", advocateUserId.toString());
        proceedings.put("proceedings", "Evidence recorded and matter adjourned");
        proceedings.put("outcome", "ADJOURNED");
        proceedings.put("stageId", STAGE_EVIDENCE.toString());
        proceedings.put("nextHearingDate", next.toString());
        proceedings.put("nextHearingPurposeId", PURPOSE_EVIDENCE.toString());
        proceedings.put("remarks", "next date granted");
        perform(post("/api/v1/hearings/" + hearingIdOn(original, caseId) + "/proceedings"), adminToken, proceedings)
                .andExpect(status().isOk());

        // Case master updated atomically.
        String detail = getJson("/api/v1/cases/" + caseId, adminToken).getResponse().getContentAsString();
        var self = objectMapper.readTree(detail).get("self");
        assertThat(self.get("stageName").asText()).isEqualTo("Evidence");
        assertThat(self.get("nextHearingDate").asText()).isEqualTo(next.toString());
        assertThat(self.get("previousHearingDate").asText()).isEqualTo(original.toString());

        // History is appended, never overwritten; diary keeps the original slot as updated.
        String history = getJson("/api/v1/cases/" + caseId + "/history", adminToken)
                .getResponse().getContentAsString();
        var historyRows = objectMapper.readTree(history);
        assertThat(historyRows.size()).isEqualTo(1);
        assertThat(historyRows.get(0).get("outcome").asText()).isEqualTo("ADJOURNED");
        assertThat(historyRows.get(0).get("nextHearingDate").asText()).isEqualTo(next.toString());

        var originalItems = objectMapper.readTree(diaryJson(original)).get("items");
        boolean stillVisible = false;
        boolean markedUpdated = false;
        for (int i = 0; i < originalItems.size(); i++) {
            if (caseId.toString().equals(originalItems.get(i).get("caseId").asText())) {
                stillVisible = true;
                markedUpdated = originalItems.get(i).get("updated").asBoolean();
            }
        }
        assertThat(stillVisible).isTrue();
        assertThat(markedUpdated).isTrue();

        // Exactly one hearing exists on the next date: the created schedule, plus a
        // duplicate schedule attempt for the same date fails with 409.
        Map<String, Object> duplicate = Map.of("hearingDate", next.toString(),
                "hearingPurposeId", PURPOSE_EVIDENCE.toString());
        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken, duplicate)
                .andExpect(status().isConflict());

        int count = 0;
        var nextItems = objectMapper.readTree(diaryJson(next)).get("items");
        for (int i = 0; i < nextItems.size(); i++) {
            if (caseId.toString().equals(nextItems.get(i).get("caseId").asText())) {
                count++;
            }
        }
        assertThat(count).isEqualTo(1);
    }

    @Test
    void proceedingsWithoutNextDateSurfacesInAwaitingNextDateAndSecondRecordingConflicts() throws Exception {
        UUID courtId = createCourt("Awaiting Court");
        LocalDate date = LocalDate.now().plusDays(2);
        UUID caseId = createCase(adminToken, courtId, date, null);
        UUID hearingId = hearingIdOn(date, caseId);

        Map<String, Object> proceedings = Map.of("proceedings", "Arguments part-heard", "outcome", "ARGUMENTS_HEARD",
                "remarks", "no next date given");
        perform(post("/api/v1/hearings/" + hearingId + "/proceedings"), adminToken, proceedings)
                .andExpect(status().isOk());

        String caseRef = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self").get("internalRef").asText();
        assertThat(awaitingJson()).contains(caseRef);

        // Append-only: recording again conflicts.
        perform(post("/api/v1/hearings/" + hearingId + "/proceedings"), adminToken, proceedings)
                .andExpect(status().isConflict());
    }

    @Test
    void unrecordedPastHearingSurfacesInPendingUpdates() throws Exception {
        UUID courtId = createCourt("Pending Court");
        UUID caseId = createCase(adminToken, courtId, LocalDate.now().plusDays(30), null);
        // Schedule a hearing yesterday and leave it unrecorded.
        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken,
                        Map.of("hearingDate", LocalDate.now().minusDays(1).toString(),
                                "hearingPurposeId", PURPOSE_APPEARANCE.toString()))
                .andExpect(status().isOk());
        String caseRef = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self").get("internalRef").asText();
        String pending = pendingJson();
        assertThat(pending).contains(caseRef);
        // The same case is not in the awaiting list because the latest hearing is scheduled, not completed.
        assertThat(awaitingJson()).doesNotContain(caseRef);
    }

    @Test
    void disposedCaseCannotBeScheduledUntilAdminReopens() throws Exception {
        UUID courtId = createCourt("Disposed Court");
        LocalDate date = LocalDate.now().plusDays(4);
        UUID caseId = createCase(adminToken, courtId, date, null);

        Map<String, Object> dispose = Map.of("proceedings", "Matter disposed", "outcome", "DISPOSED");
        perform(post("/api/v1/hearings/" + hearingIdOn(date, caseId) + "/proceedings"), adminToken, dispose)
                .andExpect(status().isOk());

        String detail = getJson("/api/v1/cases/" + caseId, adminToken).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(detail).get("self").get("status").asText()).isEqualTo("DISPOSED");

        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken,
                        Map.of("hearingDate", LocalDate.now().plusDays(40).toString()))
                .andExpect(status().isConflict());

        // Non-admin reopen is denied, admin reopen re-enables scheduling.
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), advocateToken,
                Map.of("status", "ACTIVE", "remarks", "restored")).andExpect(status().isForbidden());
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "ACTIVE", "remarks", "restored")).andExpect(status().isOk());
        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken,
                        Map.of("hearingDate", LocalDate.now().plusDays(41).toString()))
                .andExpect(status().isOk());
    }

    @Test
    void daySummaryTotalsAgreeWithDiaryRowsAndDashboardCountsAreConsistent() throws Exception {
        UUID courtId = createCourt("Summary Court");
        LocalDate date = LocalDate.now().plusDays(5);
        UUID recordedId = createCase(adminToken, courtId, date, null);
        UUID pendingId = createCase(adminToken, courtId, date, null);

        perform(post("/api/v1/hearings/" + hearingIdOn(date, recordedId) + "/proceedings"), adminToken,
                Map.of("proceedings", "Recorded for summary", "outcome", "ADJOURNED",
                        "nextHearingDate", date.plusDays(2).toString())).andExpect(status().isOk());

        String summary = getJson("/api/v1/summary/day?date=" + date, adminToken)
                .getResponse().getContentAsString();
        var summaryTree = objectMapper.readTree(summary);
        var totals = summaryTree.get("totals");
        var rows = summaryTree.get("rows");
        int recordedRows = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (!rows.get(i).get("outcome").isNull()) {
                recordedRows++;
            }
        }
        assertThat(totals.get("updated").asLong()).isEqualTo(recordedRows);
        assertThat(rows.size()).isGreaterThanOrEqualTo(2);
        assertThat(totals.get("pendingUpdates").asLong())
                .isEqualTo(objectMapper.readTree(pendingJson()).get("items").size());
        assertThat(totals.get("awaitingNextDate").asLong())
                .isEqualTo(objectMapper.readTree(awaitingJson()).get("items").size());

        String dashboard = getJson("/api/v1/dashboard", adminToken).getResponse().getContentAsString();
        var dash = objectMapper.readTree(dashboard);
        long pendingFromDash = dash.get("pendingUpdates").asLong();
        var pendingItems = objectMapper.readTree(pendingJson()).get("items");
        assertThat(pendingFromDash).isEqualTo(pendingItems.size());
        assertThat(dash.get("activeCases").asLong()).isGreaterThanOrEqualTo(1);
        long todaysItems = objectMapper.readTree(diaryJson(LocalDate.now())).get("items").size();
        assertThat(dash.get("todaysHearings").asLong()).isEqualTo(todaysItems);
    }

    @Test
    void nextHearingDateUsesEarliestUpcomingScheduledHearingAndExcludesPastDates() throws Exception {
        UUID courtId = createCourt("Next Hearing Rule Court");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate day5 = LocalDate.now().plusDays(5);
        LocalDate day12 = LocalDate.now().plusDays(12);

        // Creating a case with a past firstHearingDate must not set nextHearingDate to the past date.
        UUID caseId = createCase(adminToken, courtId, yesterday, null);
        var self = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(self.get("nextHearingDate").isNull()).isTrue();
        assertThat(pendingJson()).contains(self.get("internalRef").asText());

        // Scheduling two upcoming hearings selects the earliest date.
        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken,
                Map.of("hearingDate", day12.toString(), "hearingPurposeId", PURPOSE_APPEARANCE.toString()))
                .andExpect(status().isOk());
        perform(post("/api/v1/cases/" + caseId + "/hearings"), adminToken,
                Map.of("hearingDate", day5.toString(), "hearingPurposeId", PURPOSE_APPEARANCE.toString()))
                .andExpect(status().isOk());
        self = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(self.get("nextHearingDate").asText()).isEqualTo(day5.toString());

        // Rescheduling the earliest hearing after day12 shifts nextHearingDate to day12.
        UUID day5HearingId = hearingIdOn(day5, caseId);
        perform(post("/api/v1/hearings/" + day5HearingId + "/reschedule"), adminToken,
                Map.of("hearingDate", day12.plusDays(3).toString(), "reason", "court holiday"))
                .andExpect(status().isOk());
        self = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(self.get("nextHearingDate").asText()).isEqualTo(day12.toString());
    }

    @Test
    void caseStatusTransitionMatrixAndDisposedNextHearingRulesAreEnforced() throws Exception {
        UUID courtId = createCourt("Status Matrix Court");
        LocalDate upcoming = LocalDate.now().plusDays(15);
        UUID caseId = createCase(adminToken, courtId, upcoming, null);
        UUID pastHearingId = hearingIdOn(upcoming, caseId);

        // Allowed transitions among active states.
        for (String target : new String[]{"STAYED", "RESERVED", "ACTIVE"}) {
            perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                    Map.of("status", target)).andExpect(status().isOk());
        }

        // Unknown status is rejected.
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "UNKNOWN_STATUS")).andExpect(status().isBadRequest());

        // DISPOSED clears nextHearingDate and blocks scheduling via proceedings.
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "DISPOSED")).andExpect(status().isOk());
        var disposed = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(disposed.get("nextHearingDate").isNull()).isTrue();

        perform(post("/api/v1/hearings/" + pastHearingId + "/proceedings"), adminToken,
                Map.of("proceedings", "Attempt to schedule while disposed", "outcome", "ADJOURNED",
                        "nextHearingDate", upcoming.plusDays(10).toString()))
                .andExpect(status().isConflict());

        // From DISPOSED, only ACTIVE is allowed.
        for (String denied : new String[]{"STAYED", "RESERVED", "CLOSED", "DISPOSED"}) {
            perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                    Map.of("status", denied)).andExpect(status().isBadRequest());
        }

        // Reopening to ACTIVE recalculates nextHearingDate from existing upcoming SCHEDULED hearing.
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "ACTIVE")).andExpect(status().isOk());
        var reopened = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(reopened.get("nextHearingDate").asText()).isEqualTo(upcoming.toString());

        // CLOSED clears nextHearingDate, archives case, and only permits reopening to ACTIVE.
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "CLOSED")).andExpect(status().isOk());
        var closed = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(closed.get("nextHearingDate").isNull()).isTrue();
        for (String denied : new String[]{"STAYED", "RESERVED", "DISPOSED", "CLOSED"}) {
            perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                    Map.of("status", denied)).andExpect(status().isBadRequest());
        }
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cases/" + caseId + "/status"), adminToken,
                Map.of("status", "ACTIVE")).andExpect(status().isOk());
        var reopenedFromClosed = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(reopenedFromClosed.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(reopenedFromClosed.get("nextHearingDate").asText()).isEqualTo(upcoming.toString());
    }

    @Test
    void sameDayAndCatchUpPastNextHearingProceedingsAreAllowed() throws Exception {
        UUID courtId = createCourt("Same Day Rule Court");
        LocalDate today = LocalDate.now();
        UUID sameDayCase = createCase(adminToken, courtId, today, null);
        UUID todayHearingId = hearingIdOn(today, sameDayCase);

        // Recording today's proceedings with nextHearingDate == today succeeds without duplicating the slot.
        perform(post("/api/v1/hearings/" + todayHearingId + "/proceedings"), adminToken,
                Map.of("proceedings", "Called in morning, pass over to afternoon",
                        "outcome", "ADJOURNED", "nextHearingDate", today.toString()))
                .andExpect(status().isOk());
        int todayCount = 0;
        var todayItems = objectMapper.readTree(diaryJson(today)).get("items");
        for (int i = 0; i < todayItems.size(); i++) {
            if (sameDayCase.toString().equals(todayItems.get(i).get("caseId").asText())) {
                todayCount++;
            }
        }
        assertThat(todayCount).isEqualTo(1);

        // Catch-up: recording a past hearing with a past nextHearingDate succeeds and keeps nextHearingDate null.
        LocalDate dayMinus5 = today.minusDays(5);
        LocalDate dayMinus2 = today.minusDays(2);
        UUID catchUpCase = createCase(adminToken, courtId, dayMinus5, null);
        UUID oldHearingId = hearingIdOn(dayMinus5, catchUpCase);
        perform(post("/api/v1/hearings/" + oldHearingId + "/proceedings"), adminToken,
                Map.of("proceedings", "Catch-up entry", "outcome", "ADJOURNED",
                        "nextHearingDate", dayMinus2.toString()))
                .andExpect(status().isOk());
        var catchUpSelf = objectMapper.readTree(getJson("/api/v1/cases/" + catchUpCase, adminToken)
                .getResponse().getContentAsString()).get("self");
        assertThat(catchUpSelf.get("nextHearingDate").isNull()).isTrue();
        assertThat(hearingIdOn(dayMinus2, catchUpCase)).isNotNull();
    }
}
