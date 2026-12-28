package io.github.abdelrahmankhalil.aicommerce.inventory.internal;

import io.github.abdelrahmankhalil.aicommerce.inventory.InventoryAvailabilityDirectory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Single responsibility: Inventory's implementation of its own public
 * {@link InventoryAvailabilityDirectory} API (ADR 008). Exactly one database call
 * total - every distinct requested id is first initialized to {@code false}, then any
 * matching {@link InventoryItem} with positive on-hand quantity flips its entry to
 * {@code true}. Deliberately does not call {@code CatalogVariantDirectory}: the
 * caller already has scoped ids from Catalog in the same request, and a re-check here
 * would add a call with no additional isolation benefit.
 */
@Service
class InventoryAvailabilityDirectoryService implements InventoryAvailabilityDirectory {

    private final InventoryItemRepository inventoryItemRepository;

    InventoryAvailabilityDirectoryService(InventoryItemRepository inventoryItemRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Boolean> checkAvailability(UUID organizationId, UUID storeId, Collection<UUID> variantIds) {
        Set<UUID> distinctIds = Set.copyOf(variantIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Boolean> availability = new LinkedHashMap<>();
        for (UUID id : distinctIds) {
            availability.put(id, false);
        }

        for (InventoryItem item : inventoryItemRepository
                .findByProductVariantIdInAndStoreIdAndOrganizationId(distinctIds, storeId, organizationId)) {
            if (item.getOnHandQuantity() > 0) {
                availability.put(item.getProductVariantId(), true);
            }
        }

        return Map.copyOf(availability);
    }
}
