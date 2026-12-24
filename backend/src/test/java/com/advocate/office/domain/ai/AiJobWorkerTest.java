package com.advocate.office.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.workspace.DraftAndSummaryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

class AiJobWorkerTest {

    private static AiJobService.AiJobView job(UUID officeId, UUID userId, UUID caseId, String op,
                                              UUID leaseToken, String payload) {
        return new AiJobService.AiJobView(UUID.randomUUID(), officeId, userId, caseId, op, null,
                "RUNNING", 1, 3, "w1", leaseToken, OffsetDateTime.now().plusMinutes(2), null,
                null, null, null, null, null, null, null, false, payload,
                OffsetDateTime.now(), OffsetDateTime.now(), null);
    }

    @Test
    void failsJobWhenAccountIsDeactivatedBeforeExecution() {
        AiJobService jobs = mock(AiJobService.class);
        AiGeneration gen = mock(AiGeneration.class);
        UserRepository users = mock(UserRepository.class);
        CaseRepository cases = mock(CaseRepository.class);
        AiContextBuilder ctx = mock(AiContextBuilder.class);
        AiOutputValidator validator = mock(AiOutputValidator.class);
        DraftAndSummaryService workspace = mock(DraftAndSummaryService.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);

        UUID officeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID token = UUID.randomUUID();
        AiJobService.AiJobView j = job(officeId, userId, UUID.randomUUID(), "DRAFT", token, "{}");
        User inactive = new User();
        inactive.setId(userId);
        inactive.setOfficeId(officeId);
        inactive.setRole("ADVOCATE");
        inactive.setActive(false);

        when(jobs.claimNext(eq("w1"), any())).thenReturn(Optional.of(j));
        when(users.findByOfficeIdAndId(officeId, userId)).thenReturn(Optional.of(inactive));

        AiJobWorker worker = new AiJobWorker(jobs, gen, users, cases, ctx, validator, workspace, tx, new ObjectMapper());
        assertThat(worker.processOne("w1")).isTrue();
        verify(gen, never()).generateStructured(any(), any(), anyString(), anyString());
        verify(jobs).fail(eq(j.id()), eq("w1"), eq(token), eq(false), eq(false),
                eq("account_revoked"), anyString(), any());
    }

    @Test
    void failsJobWhenAdvocateIsNoLongerAssignedToCase() {
        AiJobService jobs = mock(AiJobService.class);
        AiGeneration gen = mock(AiGeneration.class);
        UserRepository users = mock(UserRepository.class);
        CaseRepository cases = mock(CaseRepository.class);
        AiContextBuilder ctx = mock(AiContextBuilder.class);
        AiOutputValidator validator = mock(AiOutputValidator.class);
        DraftAndSummaryService workspace = mock(DraftAndSummaryService.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);

        UUID officeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID caseId = UUID.randomUUID();
        UUID token = UUID.randomUUID();
        AiJobService.AiJobView j = job(officeId, userId, caseId, "SUMMARY", token, "{}");
        User adv = new User();
        adv.setId(userId);
        adv.setOfficeId(officeId);
        adv.setEmail("adv@example.test");
        adv.setRole("ADVOCATE");
        adv.setActive(true);
        CaseEntity other = new CaseEntity();
        other.setId(caseId);
        other.setOfficeId(officeId);
        other.setAssignedAdvocateId(UUID.randomUUID());

        when(jobs.claimNext(eq("w1"), any())).thenReturn(Optional.of(j));
        when(users.findByOfficeIdAndId(officeId, userId)).thenReturn(Optional.of(adv));
        when(cases.findByOfficeIdAndId(officeId, caseId)).thenReturn(Optional.of(other));

        AiJobWorker worker = new AiJobWorker(jobs, gen, users, cases, ctx, validator, workspace, tx, new ObjectMapper());
        assertThat(worker.processOne("w1")).isTrue();
        verify(gen, never()).generateStructured(any(), any(), anyString(), anyString());
        verify(jobs).fail(eq(j.id()), eq("w1"), eq(token), eq(false), eq(false),
                eq("forbidden"), anyString(), any());
    }
}
