package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

/**
 * The resolved Store's public bootstrap data (ADR 008) - composed directly from
 * {@code StoreSummary}, never its UUIDs.
 */
public record StorefrontBootstrap(String name, String slug, String currencyCode) {
}
