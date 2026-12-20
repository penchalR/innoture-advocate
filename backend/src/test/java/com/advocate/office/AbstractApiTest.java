package com.advocate.office;

import com.advocate.office.domain.auth.AuthService;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.reference.CaseStageRepository;
import com.advocate.office.domain.reference.CaseTypeRepository;
import com.advocate.office.domain.reference.CourtRepository;
import com.advocate.office.domain.reference.HearingPurposeRepository;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared plumbing: seeded office tokens and reference ids from Flyway V1. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractApiTest {

    @org.springframework.test.context.DynamicPropertySource
    static void database(org.springframework.test.context.DynamicPropertyRegistry properties) {
        TestPostgres.INSTANCE.register(properties);
    }

    protected static final UUID OFFICE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    protected static final UUID CASE_TYPE_CIVIL = UUID.fromString("a0000000-0000-0000-0000-000000000001");
    protected static final UUID CASE_TYPE_CRIMINAL = UUID.fromString("a0000000-0000-0000-0000-000000000002");
    protected static final UUID STAGE_FILING = UUID.fromString("b0000000-0000-0000-0000-000000000001");
    protected static final UUID STAGE_NOTICE = UUID.fromString("b0000000-0000-0000-0000-000000000002");
    protected static final UUID STAGE_EVIDENCE = UUID.fromString("b0000000-0000-0000-0000-000000000003");
    protected static final UUID PURPOSE_APPEARANCE = UUID.fromString("c0000000-0000-0000-0000-000000000001");
    protected static final UUID PURPOSE_EVIDENCE = UUID.fromString("c0000000-0000-0000-0000-000000000002");

    protected String adminToken;
    protected String advocateToken;
    protected String assistantToken;
    protected UUID advocateUserId;
    protected UUID assistantUserId;

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected AuthService authService;
    @Autowired
    protected CourtRepository courtRepo;
    @Autowired
    protected com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @BeforeAll
    void setUpUsersAndTokens() {
        adminToken = login("admin@demo.in", "admin123");
        User advocate = authService.createUser(OFFICE_ID, "Test Advocate",
                "advocate-" + UUID.randomUUID() + "@demo.in", "advocate123", "ADVOCATE");
        User assistant = authService.createUser(OFFICE_ID, "Test Clerk",
                "assistant-" + UUID.randomUUID() + "@demo.in", "assistant123", "ASSISTANT");
        advocateUserId = advocate.getId();
        assistantUserId = assistant.getId();
        advocateToken = login(advocate.getEmail(), "advocate123");
        assistantToken = login(assistant.getEmail(), "assistant123");
    }

    protected String login(String email, String password) {
        try {
            String body = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password));
            MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk())
                    .andReturn();
            return objectMapper.readTree(result.getResponse().getContentAsString())
                    .get("token").asText();
        } catch (Exception ex) {
            throw new IllegalStateException("Login failed for " + email, ex);
        }
    }

    protected UUID createCourt(String name) {
        com.advocate.office.domain.reference.Court court = new com.advocate.office.domain.reference.Court();
        court.setId(UUID.randomUUID());
        court.setOfficeId(OFFICE_ID);
        court.setName(name);
        court.setLocation("Test Location");
        return courtRepo.save(court).getId();
    }

    protected UUID createCase(String token, UUID courtId, LocalDate hearingDate, UUID assignedAdvocate)
            throws Exception {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("caseNumber", "TEST-" + UUID.randomUUID());
        body.put("caseYear", LocalDate.now().getYear());
        body.put("caseTypeId", CASE_TYPE_CIVIL.toString());
        body.put("title", "Test case " + UUID.randomUUID());
        body.put("courtId", courtId.toString());
        body.put("stageId", STAGE_FILING.toString());
        body.put("priority", "NORMAL");
        if (assignedAdvocate != null) {
            body.put("assignedAdvocateId", assignedAdvocate.toString());
        }
        if (hearingDate != null) {
            body.put("firstHearingDate", hearingDate.toString());
            body.put("firstHearingPurposeId", PURPOSE_APPEARANCE.toString());
        }
        MvcResult result = perform(post("/api/v1/cases"), token, body).andExpect(status().isOk()).andReturn();
        return UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
    }

    protected org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder jsonPost(String url,
                                                                                                java.util.Map<String, Object> body) {
        return post(url).contentType(MediaType.APPLICATION_JSON);
    }

    protected org.springframework.test.web.servlet.ResultActions perform(
            MockHttpServletRequestBuilder builder, String token, Object body) throws Exception {
        MockHttpServletRequestBuilder request = builder.header("Authorization", "Bearer " + token);
        if (body != null) {
            request = request.contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(request);
    }

    protected org.springframework.test.web.servlet.ResultActions authed(MockHttpServletRequestBuilder builder,
                                                                       String token) throws Exception {
        return mockMvc.perform(builder.header("Authorization", "Bearer " + token));
    }

    protected MvcResult getJson(String url, String token) throws Exception {
        return authed(get(url), token).andExpect(status().isOk()).andReturn();
    }
}
