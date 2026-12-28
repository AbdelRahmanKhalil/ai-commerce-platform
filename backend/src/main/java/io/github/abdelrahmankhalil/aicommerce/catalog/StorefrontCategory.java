package io.github.abdelrahmankhalil.aicommerce.catalog;

/**
 * A publicly visible Category (ADR 008) - exposes only {@code slug}/{@code name},
 * never the Category UUID.
 */
public record StorefrontCategory(String slug, String name) {
}
