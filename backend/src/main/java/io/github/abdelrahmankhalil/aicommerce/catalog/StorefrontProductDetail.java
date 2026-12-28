package io.github.abdelrahmankhalil.aicommerce.catalog;

import java.util.List;

/**
 * A publicly visible Product's full detail (ADR 008) - only ACTIVE Variants and all
 * ordered Images, never Product/Category UUID, SKU, or raw lifecycle status.
 */
public record StorefrontProductDetail(String slug, String title, String description, List<StorefrontImageRef> images,
                                       List<StorefrontVariantDetail> activeVariants) {
}
