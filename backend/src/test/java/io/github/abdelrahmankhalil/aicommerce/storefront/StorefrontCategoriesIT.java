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
 * Category navigation is visibility-derived, not status-based (ADR 008): only
 * Categories containing at least one publicly visible Product are returned; stock
 * availability does not affect Category visibility. An unknown {@code ?category=}
 * filter is not an error.
 */
class StorefrontCategoriesIT extends AbstractStorefrontIntegrationTest {

    @Test
    void categoryWithAVisibleProductIsShown() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Category Shown");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        UUID categoryId = createCategory(ownerSubject, organizationId, storeId, "Shoes", "shoes");
        createProduct(ownerSubject, organizationId, storeId, "Visible Shoe", "visible-shoe", "ACTIVE",
                List.of(categoryId), List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE",
                        new BigDecimal("9.99"), Map.of())));

        mockMvc.perform(get("/api/storefront/categories").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0].slug").value("shoes"));
    }

    @Test
    void categoryWithOnlyHiddenOrNoProductsIsOmitted() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Category Hidden");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        createCategory(ownerSubject, organizationId, storeId, "Empty Category", "empty-category");
        UUID categoryWithHiddenProduct =
                createCategory(ownerSubject, organizationId, storeId, "Hidden Category", "hidden-category");
        createProduct(ownerSubject, organizationId, storeId, "Draft Product", "draft-product", "DRAFT",
                List.of(categoryWithHiddenProduct), List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE",
                        new BigDecimal("9.99"), Map.of())));

        mockMvc.perform(get("/api/storefront/categories").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(0));
    }

    @Test
    void categoryWhoseSoleProductIsVisibleButSoldOutIsStillShown() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Category SoldOut");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        UUID categoryId = createCategory(ownerSubject, organizationId, storeId, "Sold Out", "sold-out");
        createProduct(ownerSubject, organizationId, storeId, "Sold Out Product", "sold-out-product", "ACTIVE",
                List.of(categoryId), List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE",
                        new BigDecimal("9.99"), Map.of())));
        // Inventory deliberately left uninitialized - sold out, but still visible.

        mockMvc.perform(get("/api/storefront/categories").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0].slug").value("sold-out"));
    }

    @Test
    void unknownCategoryFilterReturns200WithEmptyContent() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Category Unknown Filter");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront/products?category=does-not-exist")
                        .header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void categoryFilteredPaginationCountsProductsNotJoinedVariantRows() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Category Count");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        UUID categoryId = createCategory(ownerSubject, organizationId, storeId, "Multi Variant", "multi-variant");

        // ADR 006: two Variants of the same Product may not share an identical
        // attribute combination - each gets a distinct attribute.
        List<VariantSpec> threeVariants = List.of(
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("9.99"), Map.of("size", "s")),
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("12.99"), Map.of("size", "m")),
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("15.99"), Map.of("size", "l")));
        createProduct(ownerSubject, organizationId, storeId, "Multi Variant Product", "multi-variant-product",
                "ACTIVE", List.of(categoryId), threeVariants);

        mockMvc.perform(get("/api/storefront/products?category=multi-variant")
                        .header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1));
    }
}
