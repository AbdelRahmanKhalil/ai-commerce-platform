package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

/**
 * A public Product-detail lookup found no publicly visible Product for the given
 * slug (ADR 008) - covers both "doesn't exist" and "hidden" uniformly; Storefront
 * never learns which. Thrown only by {@link StorefrontService#productDetail} and
 * mapped to the same generic HTTP 404 body as {@link StorefrontNotFoundException} by
 * {@code storefront.web.StorefrontExceptionHandler}.
 */
public class StorefrontProductNotFoundException extends RuntimeException {

    public StorefrontProductNotFoundException() {
        super("Product not found");
    }
}
