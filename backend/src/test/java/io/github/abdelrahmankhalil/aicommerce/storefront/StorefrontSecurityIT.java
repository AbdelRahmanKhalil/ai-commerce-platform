package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The anonymous security boundary (ADR 008): exactly GET/HEAD
 * {@code /api/storefront/**} are {@code permitAll}; every other HTTP method
 * continues through the existing authenticated default, even though it shares the
 * same path prefix. A staff endpoint elsewhere in the system must still require a
 * JWT (regression check, not a full re-test).
 */
class StorefrontSecurityIT extends AbstractStorefrontIntegrationTest {

    @Test
    void anonymousGetBootstrapSucceedsWithoutAJwt() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Security Get");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousHeadBootstrapSucceedsWithoutAJwt() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Security Head");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(head("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk());
    }

    @Test
    void postToAStorefrontPathStillRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/storefront/anything").header(HttpHeaders.HOST, "shop.example.test"))
                .andExpect(status().is4xxClientError())
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    org.assertj.core.api.Assertions.assertThat(status).isIn(401, 403);
                });
    }

    @Test
    void anExistingStaffEndpointStillRequiresAJwt() throws Exception {
        mockMvc.perform(get("/api/organizations/{orgId}/stores/{storeId}/products", UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    org.assertj.core.api.Assertions.assertThat(status).isIn(401, 403);
                });
    }
}
