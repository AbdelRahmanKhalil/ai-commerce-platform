package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A separate {@code storefront.base-domain=localhost} override (shadowing the
 * shared {@code example.test} test default declared on {@link
 * AbstractStorefrontIntegrationTest}), proving {@code shop.localhost:8080} resolves -
 * mirroring a local-dev deployment where the configured base domain is itself
 * {@code localhost}.
 */
@TestPropertySource(properties = "storefront.base-domain=localhost")
class StorefrontLocalhostBaseDomainIT extends AbstractStorefrontIntegrationTest {

    @Test
    void shopDotLocalhostWithPortResolvesUnderLocalBaseDomain() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Localhost");
        String slug = "shop";
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "shop.localhost:8080"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }
}
