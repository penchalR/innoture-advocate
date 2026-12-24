package com.advocate.office;

import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaginationValidationTest extends AbstractApiTest {
    @Test void rejectsInvalidBoundsAndPreservesExistingLargePages() throws Exception {
        for (String query : new String[]{"size=0", "size=-1", "size=501", "page=-1"}) {
            authed(get("/api/v1/cases?" + query), adminToken).andExpect(status().isBadRequest());
        }
        authed(get("/api/v1/cases?size=500"), adminToken).andExpect(status().isOk());
    }
}
