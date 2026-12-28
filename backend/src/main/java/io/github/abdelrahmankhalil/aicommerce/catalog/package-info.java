/**
 * Catalog module: Product, ProductVariant, Category, ProductCategory, and
 * ProductImage - all Store-scoped per ADR 006. This module is closed. Its root
 * package exposes two intentionally small cross-module Java APIs:
 * {@link io.github.abdelrahmankhalil.aicommerce.catalog.CatalogVariantDirectory},
 * added per ADR 007 once Inventory became catalog's first concrete cross-module
 * consumer - scoped ProductVariant existence/identity only, never the
 * {@code ProductVariant} JPA entity, repositories, Product data, SKU, price,
 * attributes, categories, images, or Variant status; and
 * {@link io.github.abdelrahmankhalil.aicommerce.catalog.CatalogStorefrontDirectory},
 * added per ADR 008 as the hosted storefront's public read API - it enforces, not
 * merely reports, public visibility ({@code status == ACTIVE} and at least one
 * {@code ACTIVE} Variant), returns only ACTIVE Variants in any projection, and never
 * exposes raw lifecycle status, SKU, or Product/Category UUID. Implementation types
 * (entities, repositories, application services) live under {@code catalog.internal},
 * and the HTTP surface lives under {@code catalog.web}. Catalog depends on
 * {@code tenancy} only through its public {@code TenancyAuthorization}/
 * {@code StoreDirectory} API - never {@code tenancy.internal}, tenancy's JPA
 * entities, or tenancy's repositories.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Catalog")
package io.github.abdelrahmankhalil.aicommerce.catalog;
