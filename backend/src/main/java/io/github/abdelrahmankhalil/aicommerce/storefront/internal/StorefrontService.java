package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import io.github.abdelrahmankhalil.aicommerce.catalog.CatalogStorefrontDirectory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontCategory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductSummary;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantRef;
import io.github.abdelrahmankhalil.aicommerce.inventory.InventoryAvailabilityDirectory;
import io.github.abdelrahmankhalil.aicommerce.tenancy.StoreSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Single responsibility: orchestrates public Store resolution and composes public
 * Catalog + Inventory data into Storefront's response shapes (ADR 008). Deliberately
 * not {@code @Transactional}: each Catalog/Inventory call already opens its own short
 * read-only transaction, and wrapping the whole orchestration would only widen a
 * connection hold for zero benefit. Catalog and Inventory are read as two independent
 * point-in-time snapshots within one request - a Variant's stock may legitimately
 * change between the two reads; this is accepted browse-time staleness, not solved
 * here.
 * <p>
 * Public endpoints never pass an {@code organizationId}/{@code storeId} supplied by
 * the browser - every downstream call uses the ids carried on the {@link
 * StoreSummary} that host resolution already authoritatively established.
 */
@Service
public class StorefrontService {

    private final StorefrontHostResolver hostResolver;
    private final CatalogStorefrontDirectory catalogStorefrontDirectory;
    private final InventoryAvailabilityDirectory inventoryAvailabilityDirectory;

    StorefrontService(StorefrontHostResolver hostResolver, CatalogStorefrontDirectory catalogStorefrontDirectory,
                       InventoryAvailabilityDirectory inventoryAvailabilityDirectory) {
        this.hostResolver = hostResolver;
        this.catalogStorefrontDirectory = catalogStorefrontDirectory;
        this.inventoryAvailabilityDirectory = inventoryAvailabilityDirectory;
    }

    public StoreSummary resolveStore(String hostHeaderValue) {
        return hostResolver.resolve(hostHeaderValue);
    }

    public StorefrontBootstrap bootstrap(StoreSummary store) {
        return new StorefrontBootstrap(store.name(), store.slug(), store.currencyCode());
    }

    public List<StorefrontCategory> categories(StoreSummary store) {
        return catalogStorefrontDirectory.listPublicCategories(store.organizationId(), store.id());
    }

    public StorefrontProductPage products(StoreSummary store, String categorySlug, int page, int size) {
        Pageable pageable = StorefrontPaging.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<StorefrontProductSummary> result =
                catalogStorefrontDirectory.listPublicProducts(store.organizationId(), store.id(), categorySlug, pageable);

        List<UUID> variantIds = result.getContent().stream()
                .flatMap(summary -> summary.activeVariants().stream())
                .map(StorefrontVariantRef::id)
                .toList();
        // One batch availability call for the whole page, never per-Product.
        Map<UUID, Boolean> availability =
                inventoryAvailabilityDirectory.checkAvailability(store.organizationId(), store.id(), variantIds);

        List<StorefrontProductCard> cards = result.getContent().stream()
                .map(summary -> toCard(summary, store.currencyCode(), availability))
                .toList();

        return new StorefrontProductPage(cards, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    public StorefrontProductDetailView productDetail(StoreSummary store, String productSlug) {
        StorefrontProductDetail detail = catalogStorefrontDirectory
                .findPublicProduct(store.organizationId(), store.id(), productSlug)
                .orElseThrow(StorefrontProductNotFoundException::new);

        List<UUID> variantIds = detail.activeVariants().stream().map(StorefrontVariantDetail::id).toList();
        // One batch availability call for this Product's Variants.
        Map<UUID, Boolean> availability =
                inventoryAvailabilityDirectory.checkAvailability(store.organizationId(), store.id(), variantIds);

        List<StorefrontVariantView> variants = detail.activeVariants().stream()
                .map(variant -> new StorefrontVariantView(variant.id(), variant.attributes(), variant.price(),
                        availability.getOrDefault(variant.id(), false)))
                .toList();

        return new StorefrontProductDetailView(detail.slug(), detail.title(), detail.description(), detail.images(),
                variants);
    }

    private static StorefrontProductCard toCard(StorefrontProductSummary summary, String currencyCode,
                                                  Map<UUID, Boolean> availability) {
        List<BigDecimal> prices = summary.activeVariants().stream().map(StorefrontVariantRef::price).toList();
        BigDecimal priceMin = prices.stream().min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal priceMax = prices.stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        boolean inStock = summary.activeVariants().stream()
                .anyMatch(variant -> availability.getOrDefault(variant.id(), false));
        return new StorefrontProductCard(summary.slug(), summary.title(), summary.primaryImage(), priceMin, priceMax,
                currencyCode, inStock);
    }
}
