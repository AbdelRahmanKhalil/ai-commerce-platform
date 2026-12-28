package io.github.abdelrahmankhalil.aicommerce.inventory.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    /**
     * The only way an InventoryItem is ever looked up at the application boundary -
     * never a bare {@code findById} - so a foreign Store/Organization reference fails
     * safely.
     */
    Optional<InventoryItem> findByProductVariantIdAndStoreIdAndOrganizationId(UUID productVariantId, UUID storeId,
                                                                                UUID organizationId);

    Page<InventoryItem> findByStoreIdAndOrganizationId(UUID storeId, UUID organizationId, Pageable pageable);

    /**
     * {@code InventoryAvailabilityDirectory}'s sole batch lookup (ADR 008) - scoped by
     * storeId/organizationId together with the requested ids in this single query's
     * own WHERE clause, so a foreign Store's Variant id can never resolve present
     * here.
     */
    List<InventoryItem> findByProductVariantIdInAndStoreIdAndOrganizationId(Collection<UUID> productVariantIds,
                                                                             UUID storeId, UUID organizationId);
}
