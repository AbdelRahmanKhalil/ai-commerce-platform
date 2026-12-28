package io.github.abdelrahmankhalil.aicommerce.catalog;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * A single ACTIVE Variant on a public Product detail page (ADR 008). {@code id} is
 * the sole internal identifier Storefront exposes anywhere; {@code attributes} is the
 * same flat {@code String -> String} map stored on {@code ProductVariant} - never the
 * SKU or raw lifecycle status.
 */
public record StorefrontVariantDetail(UUID id, Map<String, String> attributes, BigDecimal price) {
}
