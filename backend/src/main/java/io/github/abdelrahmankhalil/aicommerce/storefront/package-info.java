/**
 * Storefront module (ADR 008): owns anonymous/public storefront HTTP endpoints,
 * hostname-to-Store resolution orchestration, and composition of public Catalog +
 * Inventory data into storefront responses. This module is closed and exposes no
 * public Java API of its own in this slice - no backend module consumes it; its root
 * package intentionally holds only this module declaration. It owns no persistence.
 * Implementation types (host resolution, configuration, orchestration) live under
 * {@code storefront.internal}, and the HTTP surface lives under {@code
 * storefront.web}. Storefront depends only on the public (root-package) APIs of
 * {@code tenancy} ({@code StoreDirectory}/{@code StoreSummary}), {@code catalog}
 * ({@code CatalogStorefrontDirectory}), and {@code inventory} ({@code
 * InventoryAvailabilityDirectory}) - never any {@code .internal} package, entity, or
 * repository of another module.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Storefront")
package io.github.abdelrahmankhalil.aicommerce.storefront;
