package io.github.abdelrahmankhalil.aicommerce.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Catalog's second intentionally public cross-module Java contract (ADR 008),
 * alongside {@link CatalogVariantDirectory}. Enforces, not merely reports, public
 * visibility: a Product is visible only when {@code status == ACTIVE} and it has at
 * least one {@code ACTIVE} Variant; a Product that is {@code DRAFT}, {@code ARCHIVED},
 * or {@code ACTIVE} with zero {@code ACTIVE} Variants is hidden (absent from listings,
 * {@code Optional.empty()} by slug). Only ACTIVE Variants are ever returned in any
 * projection. Category navigation is visibility-derived: only Categories with at
 * least one visible Product are returned. Storefront never receives raw lifecycle
 * state and never reimplements this rule itself.
 * <p>
 * {@code Page}/{@code Pageable} are used directly across this module boundary - this
 * is an in-process call within one modular monolith, not a serialization boundary.
 */
public interface CatalogStorefrontDirectory {

    /** Categories containing at least one publicly visible Product, ordered by name. */
    List<StorefrontCategory> listPublicCategories(UUID organizationId, UUID storeId);

    /**
     * Publicly visible Products, optionally filtered to one Category by slug. An
     * unknown {@code categorySlug} returns an empty {@link Page} directly - this is
     * not an error case; a filter parameter that matches nothing is simply an empty
     * result.
     */
    Page<StorefrontProductSummary> listPublicProducts(UUID organizationId, UUID storeId, String categorySlug,
                                                       Pageable pageable);

    /**
     * Resolves a single publicly visible Product by slug. {@code Optional.empty()}
     * covers both "doesn't exist" and "hidden" uniformly - callers must never learn
     * which.
     */
    Optional<StorefrontProductDetail> findPublicProduct(UUID organizationId, UUID storeId, String productSlug);
}
