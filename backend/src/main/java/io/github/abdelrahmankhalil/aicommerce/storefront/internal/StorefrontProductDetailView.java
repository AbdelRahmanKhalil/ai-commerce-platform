package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontImageRef;

import java.util.List;

/**
 * A public Product's full detail (ADR 008), composed by {@link StorefrontService}
 * from Catalog's {@code StorefrontProductDetail} plus Inventory's batch availability
 * result for its Variants.
 */
public record StorefrontProductDetailView(String slug, String title, String description,
                                           List<StorefrontImageRef> images, List<StorefrontVariantView> variants) {
}
