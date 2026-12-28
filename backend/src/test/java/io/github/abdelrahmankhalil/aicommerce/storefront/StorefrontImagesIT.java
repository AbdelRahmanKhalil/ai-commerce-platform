package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Public image ordering (ADR 008): primary image = lowest position; detail images
 * ordered ascending by position; zero images -> {@code primaryImage} null, {@code
 * images} empty.
 */
class StorefrontImagesIT extends AbstractStorefrontIntegrationTest {

    @Test
    void primaryImageIsTheLowestPositionAndDetailImagesAreOrderedAscending() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Images Ordered");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");

        Map<String, Object> body = Map.of(
                "title", "Gallery Product",
                "slug", "gallery-product",
                "status", "ACTIVE",
                "categoryIds", List.of(),
                "variants", List.of(Map.of(
                        "sku", "SKU-" + UUID.randomUUID(),
                        "status", "ACTIVE",
                        "price", new BigDecimal("9.99").toString(),
                        "attributes", Map.of())),
                "images", List.of(
                        Map.of("url", "https://example.com/a.png", "altText", "A"),
                        Map.of("url", "https://example.com/b.png", "altText", "B"),
                        Map.of("url", "https://example.com/c.png", "altText", "C")));

        mockMvc.perform(post(productsUrl(organizationId, storeId))
                        .with(jwtSubject(ownerSubject))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        String host = slug + ".example.test";

        mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].primaryImage.url").value("https://example.com/a.png"))
                .andExpect(jsonPath("$.content[0].primaryImage.altText").value("A"));

        mockMvc.perform(get("/api/storefront/products/{slug}", "gallery-product").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images[0].url").value("https://example.com/a.png"))
                .andExpect(jsonPath("$.images[1].url").value("https://example.com/b.png"))
                .andExpect(jsonPath("$.images[2].url").value("https://example.com/c.png"));
    }

    @Test
    void zeroImagesYieldsNullPrimaryImageAndEmptyImagesList() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Images None");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, "EGP");
        createSimpleProduct(ownerSubject, organizationId, storeId, "No Image Product", "no-image-product",
                new BigDecimal("9.99"));

        String host = slug + ".example.test";

        String listJson = mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(listJson).get("content").get(0).get("primaryImage").isNull()).isTrue();

        mockMvc.perform(get("/api/storefront/products/{slug}", "no-image-product").header(HttpHeaders.HOST, host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.images.length()").value(0));
    }
}
