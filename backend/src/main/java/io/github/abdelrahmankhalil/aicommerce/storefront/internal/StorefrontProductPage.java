package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import java.util.List;

/**
 * A page of public Product listing cards (ADR 008) - a minimal, explicit shape,
 * deliberately not Spring Data's {@code Page} itself, to keep JPA/Spring Data types
 * out of {@code storefront.web}'s HTTP contract.
 */
public record StorefrontProductPage(List<StorefrontProductCard> content, int page, int size, long totalElements,
                                     int totalPages) {
}
