package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Shared page/size bounds for Storefront's public listing endpoint, duplicated
 * locally rather than depending on {@code catalog.internal.CatalogPaging} - Storefront
 * cannot import {@code catalog.internal} at all, and this mirrors Inventory's own
 * precedent of locally duplicating this small helper rather than coupling two
 * modules' internal packages together. There is deliberately no sorting DSL - callers
 * never influence ordering, only page/size.
 */
final class StorefrontPaging {

    static final int MAX_SIZE = 100;

    private StorefrontPaging() {
    }

    static Pageable of(int page, int size, Sort sort) {
        if (page < 0) {
            throw new StorefrontInvalidPagingParametersException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new StorefrontInvalidPagingParametersException("size must be between 1 and " + MAX_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }
}
