package com.advocate.office.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.advocate.office.config.AdminBootstrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

class WebAccessTest {
    final IapPolicyClient client = mock(IapPolicyClient.class);
    final WebAccess access = new WebAccess(client, true);
    final User user = new User();

    WebAccessTest() {
        user.setEmail("Test@innoture.co.in");
        user.setOfficeId(AdminBootstrapper.OFFICE_ID);
        user.setActive(true);
    }

    @Test void grantAndRevokePreserveOtherBindings() throws Exception {
        ObjectNode policy = (ObjectNode) new ObjectMapper().readTree("""
                {"etag":"v1","version":3,"bindings":[
                {"role":"roles/iap.httpsResourceAccessor","members":["user:other@innoture.co.in"]},
                {"role":"roles/iap.httpsResourceAccessor","members":["user:test@innoture.co.in"],"condition":{"title":"limited"}},
                {"role":"roles/other","members":["user:test@innoture.co.in"]}]}
                """);
        ObjectNode original = policy.deepCopy();
        when(client.token()).thenReturn("token");
        when(client.read("token")).thenReturn(policy);
        assertThat(access.snapshot(List.of(user)).apply(user)).isEqualTo(WebAccess.Status.PENDING);
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.GRANTED);
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.GRANTED);
        assertThat(access.snapshot(List.of(user)).apply(user)).isEqualTo(WebAccess.Status.GRANTED);
        verify(client).write("token", policy);
        user.setActive(false);
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.REVOKED);
        assertThat(policy).isEqualTo(original);
        verify(client, times(2)).write("token", policy);
    }

    @Test void excludesOtherOfficesAndExternalDomains() {
        user.setOfficeId(UUID.randomUUID());
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.MANUAL);
        user.setOfficeId(AdminBootstrapper.OFFICE_ID);
        user.setEmail("someone@innoture.co.in.example.com");
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.MANUAL);
        verifyNoInteractions(client);
    }

    @Test void failureIsVisibleAndRetryable() throws Exception {
        when(client.token()).thenThrow(new java.io.IOException());
        assertThat(access.sync(user)).isEqualTo(WebAccess.Status.UNAVAILABLE);
        assertThat(access.snapshot(List.of(user)).apply(user)).isEqualTo(WebAccess.Status.UNAVAILABLE);
    }

    @Test void cloudAccessUsesServiceIdentityAndPreservesPolicyVersion() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        String resource = "https://iap.googleapis.com/v1/projects/576788547384/"
                + "iap_web/cloud_run-asia-south1/services/advocate";
        server.expect(requestTo("http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token"))
                .andExpect(header("Metadata-Flavor", "Google"))
                .andRespond(withSuccess("{\"access_token\":\"fake\"}", APPLICATION_JSON));
        server.expect(requestTo(resource + ":getIamPolicy"))
                .andExpect(header("Authorization", "Bearer fake"))
                .andRespond(withSuccess("{\"etag\":\"sample\"}", APPLICATION_JSON));
        server.expect(requestTo(resource + ":setIamPolicy"))
                .andExpect(header("Authorization", "Bearer fake"))
                .andExpect(content().json("""
                    {"policy":{"etag":"sample","bindings":[{"role":"roles/iap.httpsResourceAccessor",
                    "members":["user:test@innoture.co.in"]}]}}
                    """, true))
                .andRespond(withSuccess());
        var service = new WebAccess(new IapPolicyClient(builder.build()), true);
        assertThat(service.sync(user)).isEqualTo(WebAccess.Status.GRANTED);
        server.verify();
    }
}
