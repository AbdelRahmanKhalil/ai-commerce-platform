package io.github.abdelrahmankhalil.aicommerce.inventory;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Inventory's first public cross-module Java contract (ADR 008): a single batch
 * boolean in-stock lookup for the hosted storefront. A missing {@code InventoryItem}
 * or zero on-hand quantity is "not in stock". This is explicitly a browse-time signal
 * only - never an exact quantity, never a reservation/checkout guarantee, and not
 * designed around Ordering's future needs.
 */
public interface InventoryAvailabilityDirectory {

    /**
     * Returns exactly one entry per distinct requested id - never partially
     * populated - scoped to the given Organization/Store together in the query's own
     * WHERE clause, so a Variant id belonging to another Store can never resolve
     * {@code true}. An empty {@code variantIds} returns an empty map with zero
     * database calls.
     */
    Map<UUID, Boolean> checkAvailability(UUID organizationId, UUID storeId, Collection<UUID> variantIds);
}
