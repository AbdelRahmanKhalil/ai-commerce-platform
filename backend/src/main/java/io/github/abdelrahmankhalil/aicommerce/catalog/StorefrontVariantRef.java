package io.github.abdelrahmankhalil.aicommerce.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A publicly visible ACTIVE Variant's id/price, used to compose a Product listing
 * card's price range and to collect ids for Inventory's batch availability lookup
 * (ADR 008). Variant id is the sole internal identifier Storefront exposes anywhere.
 */
public record StorefrontVariantRef(UUID id, BigDecimal price) {
}
