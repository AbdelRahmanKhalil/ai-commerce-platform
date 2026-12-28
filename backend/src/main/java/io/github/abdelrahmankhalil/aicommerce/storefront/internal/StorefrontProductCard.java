package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontImageRef;

import java.math.BigDecimal;

/**
 * A public Product listing card (ADR 008), composed by {@link StorefrontService} from
 * Catalog's {@code StorefrontProductSummary} plus Inventory's batch availability
 * result: a truthful price range over ACTIVE Variants (a single amount when {@code
 * priceMin == priceMax}), {@code currencyCode} from the resolved Store only, and
 * {@code inStock} true when at least one ACTIVE Variant is in stock.
 */
public record StorefrontProductCard(String slug, String title, StorefrontImageRef primaryImage, BigDecimal priceMin,
                                     BigDecimal priceMax, String currencyCode, boolean inStock) {
}
