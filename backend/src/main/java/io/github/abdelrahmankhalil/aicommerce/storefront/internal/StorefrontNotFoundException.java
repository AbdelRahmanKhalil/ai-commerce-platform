package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

/**
 * Host resolution failed - malformed Host header, injection attempt, wrong/unknown
 * base domain, or an unknown Store slug (ADR 008). One type covering every failure
 * cause, with no distinguishing message, so a caller can never learn which case
 * occurred - thrown only by {@link StorefrontHostResolver} and mapped to a generic
 * HTTP 404 by {@code storefront.web.StorefrontExceptionHandler}.
 */
public class StorefrontNotFoundException extends RuntimeException {

    public StorefrontNotFoundException() {
        super("Store not found");
    }
}
