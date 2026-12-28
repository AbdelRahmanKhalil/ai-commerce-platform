package io.github.abdelrahmankhalil.aicommerce.catalog.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface ProductImageRepository extends JpaRepository<ProductImage, UUID> {

    List<ProductImage> findByProductIdAndStoreIdAndOrganizationIdOrderByPositionAsc(UUID productId, UUID storeId,
                                                                                      UUID organizationId);

    /**
     * Storefront's public batch Image lookup for one listing page (ADR 008): all
     * Images for the given Products in one query, ordered ascending by position so
     * the caller can take the first per group as the primary image - avoids a
     * per-Product query.
     */
    List<ProductImage> findByProductIdInAndStoreIdAndOrganizationIdOrderByPositionAsc(Collection<UUID> productIds,
                                                                                       UUID storeId,
                                                                                       UUID organizationId);

    void deleteByProductIdAndStoreIdAndOrganizationId(UUID productId, UUID storeId, UUID organizationId);
}
