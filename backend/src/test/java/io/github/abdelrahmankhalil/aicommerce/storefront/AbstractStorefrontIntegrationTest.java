package io.github.abdelrahmankhalil.aicommerce.storefront;

import tools.jackson.databind.ObjectMapper;
import io.github.abdelrahmankhalil.aicommerce.support.AbstractIntegrationTest;
import io.github.abdelrahmankhalil.aicommerce.support.TenancyFixtures;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared HTTP-level fixtures for Storefront integration tests: a deterministic,
 * non-localhost {@code storefront.base-domain} (RFC 2606's {@code example.test}), and
 * provisioning a UserAccount/Organization/Store/Product/Category/InventoryItem
 * through the real tenancy/catalog/inventory write APIs rather than seeding rows
 * directly - mirrors {@code catalog.AbstractCatalogIntegrationTest}/{@code
 * inventory.AbstractInventoryIntegrationTest}. Every public storefront request is
 * built with an explicit {@code Host} header - never relying on {@code
 * MockHttpServletRequest.getServerName()}.
 */
@TestPropertySource(properties = "storefront.base-domain=example.test")
abstract class AbstractStorefrontIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected String provisionedSubject() throws Exception {
        String subject = "subject-" + UUID.randomUUID();
        mockMvc.perform(post("/api/me").with(jwtSubject(subject))).andExpect(status().isOk());
        return subject;
    }

    protected UUID userAccountId(String subject) {
        return UUID.fromString(jdbcTemplate.queryForObject(
                "SELECT id FROM user_account WHERE keycloak_subject = ?", String.class, subject));
    }

    protected UUID addMember(String subject, UUID organizationId) {
        UUID userAccountId = userAccountId(subject);
        TenancyFixtures.addMembership(jdbcTemplate, userAccountId, organizationId, "MEMBER");
        return userAccountId;
    }

    protected UUID createOrganization(String ownerSubject, String name) throws Exception {
        String json = mockMvc.perform(post("/api/organizations")
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("organizationId").asText());
    }

    protected UUID createStore(String ownerSubject, UUID organizationId, String slug, String currencyCode)
            throws Exception {
        String json = mockMvc.perform(post("/api/organizations/{orgId}/stores", organizationId)
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Test Store",
                                "slug", slug,
                                "currencyCode", currencyCode))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("storeId").asText());
    }

    protected String productsUrl(UUID organizationId, UUID storeId) {
        return "/api/organizations/" + organizationId + "/stores/" + storeId + "/products";
    }

    protected String categoriesUrl(UUID organizationId, UUID storeId) {
        return "/api/organizations/" + organizationId + "/stores/" + storeId + "/categories";
    }

    protected String inventoryUrl(UUID organizationId, UUID storeId, UUID variantId) {
        return "/api/organizations/" + organizationId + "/stores/" + storeId + "/inventory/" + variantId;
    }

    protected UUID createCategory(String subject, UUID organizationId, UUID storeId, String name, String slug)
            throws Exception {
        String json = mockMvc.perform(post(categoriesUrl(organizationId, storeId))
                        .with(jwtSubject(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name, "slug", slug))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("categoryId").asText());
    }

    /**
     * Creates a Product with the given status, category ids, and Variants (each as
     * {@code (sku, status, price)}), with no images. Returns the Product id.
     */
    protected UUID createProduct(String subject, UUID organizationId, UUID storeId, String title, String slug,
                                  String status, List<UUID> categoryIds, List<VariantSpec> variants) throws Exception {
        Map<String, Object> body = Map.of(
                "title", title,
                "slug", slug,
                "status", status,
                "categoryIds", categoryIds,
                "variants", variants.stream()
                        .map(v -> Map.of("sku", v.sku(), "status", v.status(), "price", v.price().toString(),
                                "attributes", v.attributes()))
                        .toList(),
                "images", List.of());

        String json = mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("productId").asText());
    }

    /** Creates a single-Variant ACTIVE Product with one ACTIVE Variant, with no categories/images. */
    protected UUID createSimpleProduct(String subject, UUID organizationId, UUID storeId, String title, String slug,
                                        BigDecimal price) throws Exception {
        return createProduct(subject, organizationId, storeId, title, slug, "ACTIVE", List.of(),
                List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", price, Map.of())));
    }

    protected UUID productId(UUID storeId, String slug) {
        return UUID.fromString(jdbcTemplate.queryForObject(
                "SELECT id FROM product WHERE store_id = ? AND slug = ?", String.class, storeId, slug));
    }

    protected List<UUID> variantIdsForProduct(UUID productId) {
        return jdbcTemplate.queryForList("SELECT id FROM product_variant WHERE product_id = ?", UUID.class, productId);
    }

    protected void setOnHandQuantity(String subject, UUID organizationId, UUID storeId, UUID variantId, long quantity)
            throws Exception {
        mockMvc.perform(put(inventoryUrl(organizationId, storeId, variantId))
                        .with(jwtSubject(subject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("onHandQuantity", quantity))))
                .andExpect(status().is2xxSuccessful());
    }

    protected record VariantSpec(String sku, String status, BigDecimal price, Map<String, String> attributes) {
    }
}
