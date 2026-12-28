package io.github.abdelrahmankhalil.aicommerce.catalog.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CategoryRepository extends JpaRepository<Category, UUID> {

    Optional<Category> findByIdAndStoreIdAndOrganizationId(UUID id, UUID storeId, UUID organizationId);

    Page<Category> findByStoreIdAndOrganizationId(UUID storeId, UUID organizationId, Pageable pageable);

    long countByIdInAndStoreIdAndOrganizationId(Collection<UUID> ids, UUID storeId, UUID organizationId);

    /** Storefront's public Category-filter lookup by slug (ADR 008). */
    Optional<Category> findByStoreIdAndOrganizationIdAndSlug(UUID storeId, UUID organizationId, String slug);

    /**
     * Storefront's public Category navigation (ADR 008): visibility-derived, not
     * status-based - only Categories with at least one Product that is itself
     * publicly visible (status AND at least one Variant of variantStatus), via a
     * double-correlated EXISTS (Category -> ProductCategory -> visible Product). One
     * SQL statement, no pagination.
     */
    @Query("""
            SELECT c FROM Category c
            WHERE c.storeId = :storeId AND c.organizationId = :organizationId
              AND EXISTS (
                  SELECT 1 FROM ProductCategory pc
                  WHERE pc.categoryId = c.id AND pc.storeId = :storeId AND pc.organizationId = :organizationId
                    AND EXISTS (
                        SELECT 1 FROM Product p
                        WHERE p.id = pc.productId AND p.storeId = :storeId AND p.organizationId = :organizationId
                          AND p.status = :status
                          AND EXISTS (
                              SELECT 1 FROM ProductVariant v
                              WHERE v.productId = p.id AND v.storeId = :storeId AND v.organizationId = :organizationId
                                AND v.status = :variantStatus
                          )
                    )
              )
            ORDER BY c.name ASC
            """)
    List<Category> findPubliclyVisible(@Param("storeId") UUID storeId, @Param("organizationId") UUID organizationId,
                                        @Param("status") ProductStatus status,
                                        @Param("variantStatus") VariantStatus variantStatus);
}
