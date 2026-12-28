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
 * Storefront's own page/size validation (ADR 008, {@code StorefrontPaging}):
 * defaults, bounds, and deterministic ordering across repeated identical requests.
 */
class StorefrontPagingIT extends AbstractStorefrontIntegrationTest {

    @Test
    void defaultsAreZeroAndTwenty() throws Exception {
        String host = seedStoreWithProducts(1);

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void sizeOf100IsAccepted() throws Exception {
        String host = seedStoreWithProducts(1);

        mockMvc.perform(get("/api/storefront/products?size=100").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void sizeOf101IsRejected() throws Exception {
        String host = seedStoreWithProducts(1);

        mockMvc.perform(get("/api/storefront/products?size=101").header(HttpHeaders.HOST, host))
                .andExpect(status().isBadRequest());
    }

    @Test
    void negativePageIsRejected() throws Exception {
        String host = seedStoreWithProducts(1);

        mockMvc.perform(get("/api/storefront/products?page=-1").header(HttpHeaders.HOST, host))
                .andExpect(status().isBadRequest());
    }

    @Test
    void orderingIsDeterministicAcrossRepeatedIdenticalRequests() throws Exception {
        String host = seedStoreWithProducts(5);

        String first = mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(first).isEqualTo(second);
    }

    private String seedStoreWithProducts(int count) throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Paging " + UUID.randomUUID());
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        for (int i = 0; i < count; i++) {
            createSimpleProduct(ownerSubject, organizationId, storeId, "Paging Product " + i,
                    "paging-product-" + i + "-" + UUID.randomUUID(), new BigDecimal("9.99"));
        }
        return slug + ".example.test";
    }
}
