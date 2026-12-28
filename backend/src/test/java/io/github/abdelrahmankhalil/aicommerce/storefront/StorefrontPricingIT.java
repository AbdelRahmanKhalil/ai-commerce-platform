package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Truthful multi-Variant pricing (ADR 008): a Product listing card's price is a
 * range over its ACTIVE Variants' prices (a single amount when they coincide), never
 * collapsed to one arbitrary value; an INACTIVE Variant's price is excluded;
 * currencyCode matches the resolved Store only. BigDecimal comparisons use {@code
 * isEqualByComparingTo}, mirroring {@code catalog.PriceIT} - never float/double
 * equality.
 */
class StorefrontPricingIT extends AbstractStorefrontIntegrationTest {

    @Test
    void oneVariantYieldsMinEqualsMax() throws Exception {
        PricingFixture fixture = seed("EGP", List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE",
                new BigDecimal("19.99"), Map.of())));

        assertPrice(fixture, "19.99", "19.99", "EGP");
    }

    @Test
    void twoSamePricedActiveVariantsYieldMinEqualsMax() throws Exception {
        PricingFixture fixture = seed("EGP", List.of(
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("19.99"), Map.of("color", "red")),
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("19.99"), Map.of("color", "blue"))));

        assertPrice(fixture, "19.99", "19.99", "EGP");
    }

    @Test
    void twoDifferentlyPricedActiveVariantsYieldCorrectMinMax() throws Exception {
        PricingFixture fixture = seed("EGP", List.of(
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("10.00"), Map.of("size", "s")),
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("25.00"), Map.of("size", "l"))));

        assertPrice(fixture, "10.00", "25.00", "EGP");
    }

    @Test
    void inactiveVariantPriceIsExcludedFromTheRange() throws Exception {
        PricingFixture fixture = seed("EGP", List.of(
                new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE", new BigDecimal("10.00"), Map.of("size", "s")),
                new VariantSpec("SKU-" + UUID.randomUUID(), "INACTIVE", new BigDecimal("999.00"), Map.of("size", "xl"))));

        assertPrice(fixture, "10.00", "10.00", "EGP");
    }

    @Test
    void currencyCodeMatchesTheResolvedStoreOnly() throws Exception {
        PricingFixture fixture = seed("USD", List.of(new VariantSpec("SKU-" + UUID.randomUUID(), "ACTIVE",
                new BigDecimal("5.00"), Map.of())));

        assertPrice(fixture, "5.00", "5.00", "USD");
    }

    private void assertPrice(PricingFixture fixture, String min, String max, String currencyCode) throws Exception {
        String json = mockMvc.perform(get("/api/storefront/products").header(HttpHeaders.HOST, fixture.host()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode price = objectMapper.readTree(json).get("content").get(0).get("price");

        assertThat(new BigDecimal(price.get("min").asText())).isEqualByComparingTo(min);
        assertThat(new BigDecimal(price.get("max").asText())).isEqualByComparingTo(max);
        assertThat(price.get("currencyCode").asText()).isEqualTo(currencyCode);
    }

    private PricingFixture seed(String currencyCode, List<VariantSpec> variants) throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Pricing " + UUID.randomUUID());
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        UUID storeId = createStore(ownerSubject, organizationId, slug, currencyCode);
        createProduct(ownerSubject, organizationId, storeId, "Pricing Product", "pricing-product", "ACTIVE",
                List.of(), variants);
        return new PricingFixture(slug + ".example.test");
    }

    private record PricingFixture(String host) {
    }
}
