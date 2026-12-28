package io.github.abdelrahmankhalil.aicommerce.catalog.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByIdAndStoreIdAndOrganizationId(UUID id, UUID storeId, UUID organizationId);

    Page<Product> findByStoreIdAndOrganizationId(UUID storeId, UUID organizationId, Pageable pageable);

    Page<Product> findByStoreIdAndOrganizationIdAndStatus(UUID storeId, UUID organizationId, ProductStatus status,
                                                            Pageable pageable);

    /**
     * Storefront's public visibility: {@code status} AND at least one Variant of
     * {@code variantStatus} (ADR 008). One SELECT + Spring Data's automatically
     * derived COUNT for the {@link Page} return type - no join-fetch, so no duplicate
     * rows and correct pagination.
     */
    @Query("""
            SELECT p FROM Product p
            WHERE p.storeId = :storeId AND p.organizationId = :organizationId AND p.status = :status
              AND EXISTS (
                  SELECT 1 FROM ProductVariant v
                  WHERE v.productId = p.id AND v.storeId = :storeId AND v.organizationId = :organizationId
                    AND v.status = :variantStatus
              )
            """)
    Page<Product> findPubliclyVisible(@Param("storeId") UUID storeId, @Param("organizationId") UUID organizationId,
                                       @Param("status") ProductStatus status,
                                       @Param("variantStatus") VariantStatus variantStatus, Pageable pageable);

    /** As {@link #findPubliclyVisible}, additionally restricted to one Category's membership. */
    @Query("""
            SELECT p FROM Product p
            WHERE p.storeId = :storeId AND p.organizationId = :organizationId AND p.status = :status
              AND EXISTS (
                  SELECT 1 FROM ProductVariant v
                  WHERE v.productId = p.id AND v.storeId = :storeId AND v.organizationId = :organizationId
                    AND v.status = :variantStatus
              )
              AND EXISTS (
                  SELECT 1 FROM ProductCategory pc
                  WHERE pc.productId = p.id AND pc.storeId = :storeId AND pc.organizationId = :organizationId
                    AND pc.categoryId = :categoryId
              )
            """)
    Page<Product> findPubliclyVisibleByCategory(@Param("storeId") UUID storeId,
                                                 @Param("organizationId") UUID organizationId,
                                                 @Param("status") ProductStatus status,
                                                 @Param("variantStatus") VariantStatus variantStatus,
                                                 @Param("categoryId") UUID categoryId, Pageable pageable);

    /**
     * Storefront's public Product-detail lookup: by slug, restricted to {@code
     * status} (ADR 008) - an ACTIVE Product with zero ACTIVE Variants is handled by
     * the caller checking the Variant list separately, not by this query.
     */
    Optional<Product> findByStoreIdAndOrganizationIdAndSlugAndStatus(UUID storeId, UUID organizationId, String slug,
                                                                      ProductStatus status);
}
