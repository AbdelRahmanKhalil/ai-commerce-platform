package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Catalog public visibility (ADR 008): a Product is visible only when {@code status
 * == ACTIVE} and it has at least one {@code ACTIVE} Variant - never merely reported,
 * enforced. Checked both via the listing endpoint and the detail-by-slug endpoint.
 */
class StorefrontVisibilityIT extends AbstractStorefrontIntegrationTest {

    @Test
    void activeProductWithActiveVariantIsVisible() throws Exception {
        VisibilityFixture fixture = seed("ACTIVE", List.of("ACTIVE"));
        assertVisible(fixture);
    }

    @Test
    void draftProductWithActiveVariantIsHidden() throws Exception {
        VisibilityFixture fixture = seed("DRAFT", List.of("ACTIVE"));
        assertHidden(fixture);
    }

    @Test
    void archivedProductWithActiveVariantIsHidden() throws Exception {
        VisibilityFixture fixture = seed("ARCHIVED", List.of("ACTIVE"));
        assertHidden(fixture);
    }

    @Test
    void activeProductWithOnlyInactiveVariantIsHidden() throws Exception {
        VisibilityFixture fixture = seed("ACTIVE", List.of("INACTIVE"));
        assertHidden(fixture);
    }

    @Test
    void activeProductWithOneActiveAndOneInactiveVariantIsVisibleWithOnlyTheActiveOneReturned() throws Exception {
        VisibilityFixture fixture = seed("ACTIVE", List.of("ACTIVE", "INACTIVE"));

        mockMvc.perform(get("/api/storefront/products/{slug}", fixture.slug())
                        .header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants.length()").value(1));

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].slug").value(fixture.slug()));
    }

    @Test
    void activeProductWithAllOutOfStockActiveVariantsIsStillVisibleWithInStockFalse() throws Exception {
        VisibilityFixture fixture = seed("ACTIVE", List.of("ACTIVE"));
        // Deliberately never initialized inventory - zero onHand -> not in stock.

        mockMvc.perform(get("/api/storefront/products/{slug}", fixture.slug())
                        .header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants[0].inStock").value(false));

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].inStock").value(false));
    }

    private void assertVisible(VisibilityFixture fixture) throws Exception {
        mockMvc.perform(get("/api/storefront/products/{slug}", fixture.slug())
                        .header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].slug").value(fixture.slug()));
    }

    private void assertHidden(VisibilityFixture fixture) throws Exception {
        mockMvc.perform(get("/api/storefront/products/{slug}", fixture.slug())
                        .header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    private VisibilityFixture seed(String productStatus, List<String> variantStatuses) throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Visibility " + UUID.randomUUID());
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");

        String productSlug = "visibility-product";
        // ADR 006: two Variants of the same Product may not share an identical
        // attribute combination - each gets a distinct attribute so multi-Variant
        // fixtures don't collide on uq_product_variant_product_attributes.
        List<VariantSpec> variants = new java.util.ArrayList<>();
        int index = 0;
        for (String variantStatus : variantStatuses) {
            variants.add(new VariantSpec("SKU-" + UUID.randomUUID(), variantStatus, new BigDecimal("9.99"),
                    Map.of("variant-index", String.valueOf(index++))));
        }
        createProduct(ownerSubject, organizationId, storeId, "Visibility Product", productSlug, productStatus,
                List.of(), variants);

        return new VisibilityFixture(slug + ".example.test", productSlug);
    }

    private record VisibilityFixture(String host, String slug) {
    }
}
