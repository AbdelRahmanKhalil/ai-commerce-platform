package io.github.abdelrahmankhalil.aicommerce.catalog;

import java.util.List;

/**
 * A publicly visible Product listing card (ADR 008). {@code primaryImage} is {@code
 * null} when the Product has no images. {@code activeVariants} carries each ACTIVE
 * Variant's own (id, price) pair rather than a precomputed min/max - Storefront needs
 * the ids anyway for Inventory's batch availability call, and price-range composition
 * is Storefront's own job. Never exposes Product/Category UUID, SKU, or raw lifecycle
 * status.
 */
public record StorefrontProductSummary(String slug, String title, StorefrontImageRef primaryImage,
                                        List<StorefrontVariantRef> activeVariants) {
}
