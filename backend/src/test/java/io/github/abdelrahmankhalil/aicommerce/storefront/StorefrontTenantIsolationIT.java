package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cross-tenant isolation (ADR 004/008): two Stores, each with a Product of the
 * IDENTICAL slug, must never leak into each other's resolved response - even though
 * both Stores share the same path ({@code /api/storefront/products/{slug}}), the
 * resolved Host alone determines which Store's data is returned.
 */
class StorefrontTenantIsolationIT extends AbstractStorefrontIntegrationTest {

    @Test
    void identicalProductSlugsInDifferentStoresNeverLeakAcrossHosts() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Isolation");

        String slugA = "store-a-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeAId = createStore(ownerSubject, organizationId, slugA, "EGP");
        createSimpleProduct(ownerSubject, organizationId, storeAId, "Shared Slug Product A", "shared-slug",
                new BigDecimal("10.00"));
        UUID variantAId = variantIdsForProduct(productId(storeAId, "shared-slug")).get(0);
        setOnHandQuantity(ownerSubject, organizationId, storeAId, variantAId, 5);

        String slugB = "store-b-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeBId = createStore(ownerSubject, organizationId, slugB, "USD");
        createSimpleProduct(ownerSubject, organizationId, storeBId, "Shared Slug Product B", "shared-slug",
                new BigDecimal("20.00"));
        UUID variantBId = variantIdsForProduct(productId(storeBId, "shared-slug")).get(0);
        // Store B's Variant is left uninitialized (not in stock) - must not affect Store A.

        String responseA = mockMvc.perform(get("/api/storefront/products/{slug}", "shared-slug")
                        .header(HttpHeaders.HOST, slugA + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shared Slug Product A"))
                .andExpect(jsonPath("$.variants[0].id").value(variantAId.toString()))
                .andExpect(jsonPath("$.variants[0].inStock").value(true))
                .andReturn().getResponse().getContentAsString();
        assertThat(responseA).doesNotContain(variantBId.toString());
        assertThat(responseA).doesNotContain("Shared Slug Product B");

        String responseB = mockMvc.perform(get("/api/storefront/products/{slug}", "shared-slug")
                        .header(HttpHeaders.HOST, slugB + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shared Slug Product B"))
                .andExpect(jsonPath("$.variants[0].id").value(variantBId.toString()))
                .andExpect(jsonPath("$.variants[0].inStock").value(false))
                .andReturn().getResponse().getContentAsString();
        assertThat(responseB).doesNotContain(variantAId.toString());
        assertThat(responseB).doesNotContain("Shared Slug Product A");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slugA + ".example.test"))
                .andExpect(jsonPath("$.currencyCode").value("EGP"));
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slugB + ".example.test"))
                .andExpect(jsonPath("$.currencyCode").value("USD"));
    }
}
