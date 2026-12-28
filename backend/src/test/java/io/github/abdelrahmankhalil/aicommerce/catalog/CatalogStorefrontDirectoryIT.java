package io.github.abdelrahmankhalil.aicommerce.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The CATALOG PUBLIC API cases required by the task brief (ADR 008):
 * {@code CatalogStorefrontDirectory} enforces visibility (status == ACTIVE and at
 * least one ACTIVE Variant), returns only ACTIVE Variants in any projection, and
 * never leaks Product/Category UUID, SKU, or raw lifecycle status.
 */
class CatalogStorefrontDirectoryIT extends AbstractCatalogIntegrationTest {

    @Autowired
    private CatalogStorefrontDirectory catalogStorefrontDirectory;

    @Test
    void listPublicProductsOnlyReturnsActiveProductsWithAtLeastOneActiveVariant() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory Visibility");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");

        createVisibleProduct(ownerSubject, organizationId, storeId, "visible-one");
        createDraftProduct(ownerSubject, organizationId, storeId, "draft-one");

        Page<StorefrontProductSummary> page = catalogStorefrontDirectory.listPublicProducts(organizationId, storeId,
                null, PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).slug()).isEqualTo("visible-one");
    }

    @Test
    void findPublicProductReturnsEmptyForADraftProduct() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory Draft");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        createDraftProduct(ownerSubject, organizationId, storeId, "draft-slug");

        Optional<StorefrontProductDetail> result =
                catalogStorefrontDirectory.findPublicProduct(organizationId, storeId, "draft-slug");

        assertThat(result).isEmpty();
    }

    @Test
    void findPublicProductReturnsEmptyForAnActiveProductWithNoActiveVariants() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory NoActiveVariant");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");

        Map<String, Object> body = Map.of(
                "title", "All Inactive",
                "slug", "all-inactive",
                "status", "ACTIVE",
                "categoryIds", List.of(),
                "variants", List.of(Map.of(
                        "sku", "SKU-" + UUID.randomUUID(),
                        "status", "INACTIVE",
                        "price", new BigDecimal("9.99").toString(),
                        "attributes", Map.of())),
                "images", List.of());
        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        Optional<StorefrontProductDetail> result =
                catalogStorefrontDirectory.findPublicProduct(organizationId, storeId, "all-inactive");

        assertThat(result).isEmpty();
    }

    @Test
    void findPublicProductNeverReturnsAnInactiveVariant() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory Mixed");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");

        Map<String, Object> body = Map.of(
                "title", "Mixed Variants",
                "slug", "mixed-variants",
                "status", "ACTIVE",
                "categoryIds", List.of(),
                "variants", List.of(
                        Map.of("sku", "SKU-" + UUID.randomUUID(), "status", "ACTIVE",
                                "price", new BigDecimal("9.99").toString(), "attributes", Map.of("variant", "active")),
                        Map.of("sku", "SKU-" + UUID.randomUUID(), "status", "INACTIVE",
                                "price", new BigDecimal("1.00").toString(), "attributes", Map.of("variant", "inactive"))),
                "images", List.of());
        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        Optional<StorefrontProductDetail> result =
                catalogStorefrontDirectory.findPublicProduct(organizationId, storeId, "mixed-variants");

        assertThat(result).isPresent();
        assertThat(result.get().activeVariants()).hasSize(1);
    }

    @Test
    void listPublicCategoriesOnlyReturnsCategoriesWithAVisibleProduct() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory Categories");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID visibleCategoryId = createCategory(ownerSubject, organizationId, storeId, "Visible", "visible-category");
        createCategory(ownerSubject, organizationId, storeId, "Empty", "empty-category");

        Map<String, Object> body = Map.of(
                "title", "Categorized",
                "slug", "categorized",
                "status", "ACTIVE",
                "categoryIds", List.of(visibleCategoryId),
                "variants", List.of(Map.of("sku", "SKU-" + UUID.randomUUID(), "status", "ACTIVE",
                        "price", new BigDecimal("9.99").toString(), "attributes", Map.of())),
                "images", List.of());
        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        List<StorefrontCategory> categories = catalogStorefrontDirectory.listPublicCategories(organizationId, storeId);

        assertThat(categories).extracting(StorefrontCategory::slug).containsExactly("visible-category");
    }

    @Test
    void anUnknownCategorySlugFilterReturnsAnEmptyPage() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Storefront Directory Unknown Category");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");

        Page<StorefrontProductSummary> page = catalogStorefrontDirectory.listPublicProducts(organizationId, storeId,
                "does-not-exist", PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getContent()).isEmpty();
    }

    private void createVisibleProduct(String subject, UUID organizationId, UUID storeId, String slug) throws Exception {
        Map<String, Object> body = Map.of(
                "title", "Visible " + slug,
                "slug", slug,
                "status", "ACTIVE",
                "categoryIds", List.of(),
                "variants", List.of(Map.of("sku", "SKU-" + UUID.randomUUID(), "status", "ACTIVE",
                        "price", new BigDecimal("9.99").toString(), "attributes", Map.of())),
                "images", List.of());
        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }

    private void createDraftProduct(String subject, UUID organizationId, UUID storeId, String slug) throws Exception {
        Map<String, Object> body = Map.of(
                "title", "Draft " + slug,
                "slug", slug,
                "status", "DRAFT",
                "categoryIds", List.of(),
                "variants", List.of(Map.of("sku", "SKU-" + UUID.randomUUID(), "status", "ACTIVE",
                        "price", new BigDecimal("9.99").toString(), "attributes", Map.of())),
                "images", List.of());
        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }
}
