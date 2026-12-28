package io.github.abdelrahmankhalil.aicommerce.catalog;

/**
 * A public storefront image reference (ADR 008) - {@code altText} may be {@code null},
 * exactly reflecting the nullable {@code ProductImage.altText} column; never
 * fabricated.
 */
public record StorefrontImageRef(String url, String altText) {
}
