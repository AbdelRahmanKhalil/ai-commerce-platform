/**
 * Inventory module: {@code InventoryItem}, Store-scoped per ADR 007. This module is
 * closed. Its root package exposes one intentionally small cross-module Java API,
 * {@link io.github.abdelrahmankhalil.aicommerce.inventory.InventoryAvailabilityDirectory},
 * added per ADR 008 as Inventory's first public contract - a single batch boolean
 * in-stock lookup for the hosted storefront, never an exact quantity and never a
 * reservation/checkout guarantee. Implementation types (entities, repositories,
 * application services) live under {@code inventory.internal}, and the HTTP surface
 * lives under {@code inventory.web}. Inventory depends only on {@code tenancy}'s and
 * {@code catalog}'s public (root-package) APIs - never {@code tenancy.internal} or
 * {@code catalog.internal}, tenancy/catalog JPA entities, or their repositories.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Inventory")
package io.github.abdelrahmankhalil.aicommerce.inventory;
