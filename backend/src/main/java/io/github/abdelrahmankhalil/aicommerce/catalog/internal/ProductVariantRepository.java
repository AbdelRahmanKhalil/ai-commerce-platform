package io.github.abdelrahmankhalil.aicommerce.catalog.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {

    List<ProductVariant> findByProductIdAndStoreIdAndOrganizationId(UUID productId, UUID storeId, UUID organizationId);

    Optional<ProductVariant> findByIdAndProductIdAndStoreIdAndOrganizationId(UUID id, UUID productId, UUID storeId,
                                                                              UUID organizationId);

    /**
     * Scoped lookup for {@code CatalogVariantDirectory} (ADR 007) - never a bare
     * {@code findById}, so a Variant from another Store or Organization fails safely.
     */
    Optional<ProductVariant> findByIdAndStoreIdAndOrganizationId(UUID id, UUID storeId, UUID organizationId);

    /**
     * Storefront's public per-Product Variant lookup (ADR 008): only Variants of the
     * given status, ordered oldest-first - a new convention established only for
     * Storefront-facing queries (ProductVariant has no position field).
     */
    List<ProductVariant> findByProductIdAndStoreIdAndOrganizationIdAndStatusOrderByCreatedAtAscIdAsc(
            UUID productId, UUID storeId, UUID organizationId, VariantStatus status);

    /**
     * Storefront's public batch Variant lookup for one listing page (ADR 008): all
     * ACTIVE Variants for the given Products in one query, grouped by productId in
     * memory by the caller - avoids a per-Product query.
     */
    List<ProductVariant> findByProductIdInAndStoreIdAndOrganizationIdAndStatusOrderByCreatedAtAscIdAsc(
            Collection<UUID> productIds, UUID storeId, UUID organizationId, VariantStatus status);
}
