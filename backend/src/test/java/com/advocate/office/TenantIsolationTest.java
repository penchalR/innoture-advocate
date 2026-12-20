package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.casemgmt.HearingRepository;
import com.advocate.office.domain.client.Client;
import com.advocate.office.domain.client.ClientRepository;
import com.advocate.office.domain.task.Task;
import com.advocate.office.domain.task.TaskRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Cross-office isolation: a second tenant is invisible and probing ids yields 404. */
class TenantIsolationTest extends AbstractApiTest {

    @Autowired CaseRepository caseRepository;
    @Autowired ClientRepository clientRepository;
    @Autowired HearingRepository hearingRepository;
    @Autowired TaskRepository taskRepository;
    @Autowired com.advocate.office.domain.auth.OfficeRepository officeRepository;
    @Autowired com.advocate.office.domain.reference.CourtRepository courtRepository;

    private static final String OTHER_CASE_TITLE = "Other office secret title " + UUID.randomUUID();

    @Test
    void secondOfficeDataIsInvisibleAndProbingItsIdsReturnsNotFound() throws Exception {
        UUID otherOfficeId = UUID.randomUUID();
        Office otherOffice = new Office();
        otherOffice.setId(otherOfficeId);
        otherOffice.setName("Second Office");
        otherOffice.setCreatedAt(LocalDateTime.now());
        officeRepository.save(otherOffice);

        User otherAdmin = authService.createUser(otherOfficeId, "Other Admin",
                "other-admin-" + UUID.randomUUID() + "@demo.in", "other123", "ADMIN");
        String otherAdminToken = login(otherAdmin.getEmail(), "other123");

        Client otherClient = new Client();
        otherClient.setId(UUID.randomUUID());
        otherClient.setOfficeId(otherOfficeId);
        otherClient.setFullName("Other Office Client");
        otherClient.setCreatedAt(LocalDateTime.now());
        otherClient.setUpdatedAt(LocalDateTime.now());
        clientRepository.save(otherClient);

        com.advocate.office.domain.reference.Court otherCourt =
                new com.advocate.office.domain.reference.Court();
        otherCourt.setId(UUID.randomUUID());
        otherCourt.setOfficeId(otherOfficeId);
        otherCourt.setName("Other Office Court");
        otherCourt.setLocation("Elsewhere");
        courtRepository.save(otherCourt);

        CaseEntity otherCase = new CaseEntity();
        otherCase.setId(UUID.randomUUID());
        otherCase.setOfficeId(otherOfficeId);
        otherCase.setInternalRef("CAS-" + LocalDate.now().getYear() + "-1");
        otherCase.setCaseNumber("OTHER-1");
        otherCase.setTitle(OTHER_CASE_TITLE);
        otherCase.setCourtId(otherCourt.getId());
        otherCase.setStatus("ACTIVE");
        otherCase.setPriority("NORMAL");
        otherCase.setArchived(false);
        otherCase.setCreatedBy(otherAdmin.getId());
        otherCase.setCreatedAt(LocalDateTime.now());
        otherCase.setUpdatedAt(LocalDateTime.now());
        caseRepository.save(otherCase);

        Task otherTask = new Task();
        otherTask.setId(UUID.randomUUID());
        otherTask.setOfficeId(otherOfficeId);
        otherTask.setCaseId(otherCase.getId());
        otherTask.setTitle("Other office task " + UUID.randomUUID());
        otherTask.setPriority("NORMAL");
        otherTask.setStatus("OPEN");
        otherTask.setCreatedAt(LocalDateTime.now());
        otherTask.setUpdatedAt(LocalDateTime.now());
        taskRepository.save(otherTask);

        // Office one admin cannot see or probe office two rows.
        String list = getJson("/api/v1/cases?size=500", adminToken).getResponse().getContentAsString();
        assertThat(list).doesNotContain(OTHER_CASE_TITLE);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/cases/" + otherCase.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/clients/" + otherClient.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/tasks/" + otherTask.getId())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        // Mutating office-one data with an office-two token is impossible: ids resolve only inside the caller office.
        UUID courtId = createCourt("Isolation Court One");
        UUID officeOneCase = createCase(adminToken, courtId, null, null);
        perform(post("/api/v1/cases/" + officeOneCase + "/hearings"), otherAdminToken,
                        java.util.Map.of("hearingDate", LocalDate.now().plusDays(9).toString()))
                .andExpect(status().isNotFound());

        // Office two sees only its own case and none of office one's.
        String otherList = getJson("/api/v1/cases?size=500", otherAdminToken)
                .getResponse().getContentAsString();
        assertThat(otherList).contains(OTHER_CASE_TITLE);
        String officeOneCaseId = objectMapper.readTree(getJson("/api/v1/cases/" + officeOneCase, adminToken)
                .getResponse().getContentAsString()).get("self").get("id").asText();
        String officeOneCaseNumber = objectMapper.readTree(getJson("/api/v1/cases/" + officeOneCase, adminToken)
                .getResponse().getContentAsString()).get("self").get("caseNumber").asText();
        // internalRef sequences are per office, so assert on ids and case numbers instead.
        assertThat(otherList).doesNotContain(officeOneCaseId);
        assertThat(otherList).doesNotContain(officeOneCaseNumber);
        assertThat(hearingRepository.findByOfficeIdAndCaseIdOrderByHearingDateAsc(
                otherOfficeId, otherCase.getId())).isEmpty();
        List<Task> otherOfficeTasks = taskRepository.findByOfficeIdOrderByDueDateAsc(otherOfficeId);
        assertThat(otherOfficeTasks).extracting(Task::getTitle).contains(otherTask.getTitle());
    }
}
