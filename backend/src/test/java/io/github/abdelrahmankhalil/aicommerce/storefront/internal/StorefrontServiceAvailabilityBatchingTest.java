package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import io.github.abdelrahmankhalil.aicommerce.catalog.CatalogStorefrontDirectory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontImageRef;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductSummary;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantRef;
import io.github.abdelrahmankhalil.aicommerce.inventory.InventoryAvailabilityDirectory;
import io.github.abdelrahmankhalil.aicommerce.tenancy.StoreSummary;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A pure unit test (mocked directories, no Spring context, no database) proving
 * {@code StorefrontService} issues exactly ONE batch {@code
 * InventoryAvailabilityDirectory.checkAvailability} call per listing/detail request -
 * never a per-Variant/per-Product call (ADR 008). This is deliberately a behavioral
 * {@code Mockito.verify(times(1))} check, not a Hibernate statistics framework.
 */
class StorefrontServiceAvailabilityBatchingTest {

    private final CatalogStorefrontDirectory catalogStorefrontDirectory = mock(CatalogStorefrontDirectory.class);
    private final InventoryAvailabilityDirectory inventoryAvailabilityDirectory = mock(InventoryAvailabilityDirectory.class);
    private final StorefrontHostResolver hostResolver = mock(StorefrontHostResolver.class);
    private final StorefrontService storefrontService =
            new StorefrontService(hostResolver, catalogStorefrontDirectory, inventoryAvailabilityDirectory);

    private final StoreSummary store = new StoreSummary(UUID.randomUUID(), UUID.randomUUID(), "Test Store", "test-store",
            "EGP");

    @Test
    void productsIssuesExactlyOneBatchAvailabilityCallForTheWholePage() {
        UUID variantId1 = UUID.randomUUID();
        UUID variantId2 = UUID.randomUUID();
        UUID variantId3 = UUID.randomUUID();

        StorefrontProductSummary productA = new StorefrontProductSummary("product-a", "Product A", null,
                List.of(new StorefrontVariantRef(variantId1, new BigDecimal("10.00")),
                        new StorefrontVariantRef(variantId2, new BigDecimal("12.00"))));
        StorefrontProductSummary productB = new StorefrontProductSummary("product-b", "Product B", null,
                List.of(new StorefrontVariantRef(variantId3, new BigDecimal("15.00"))));

        Pageable pageable = PageRequest.of(0, 20);
        Page<StorefrontProductSummary> page = new PageImpl<>(List.of(productA, productB), pageable, 2);
        when(catalogStorefrontDirectory.listPublicProducts(any(), any(), any(), any())).thenReturn(page);
        when(inventoryAvailabilityDirectory.checkAvailability(any(), any(), anyCollection()))
                .thenReturn(Map.of(variantId1, true, variantId2, false, variantId3, true));

        StorefrontProductPage result = storefrontService.products(store, null, 0, 20);

        verify(inventoryAvailabilityDirectory, times(1)).checkAvailability(any(), any(), anyCollection());
        assertThat(result.content()).hasSize(2);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<UUID>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(inventoryAvailabilityDirectory).checkAvailability(eq(store.organizationId()), eq(store.id()), captor.capture());
        assertThat(captor.getValue()).containsExactlyInAnyOrder(variantId1, variantId2, variantId3);
    }

    @Test
    void productDetailIssuesExactlyOneBatchAvailabilityCallForTheProductsVariants() {
        UUID variantId1 = UUID.randomUUID();
        UUID variantId2 = UUID.randomUUID();

        StorefrontProductDetail detail = new StorefrontProductDetail("product-a", "Product A", "Description",
                List.of(new StorefrontImageRef("https://example.com/a.png", "Alt")),
                List.of(new StorefrontVariantDetail(variantId1, Map.of(), new BigDecimal("10.00")),
                        new StorefrontVariantDetail(variantId2, Map.of(), new BigDecimal("12.00"))));

        when(catalogStorefrontDirectory.findPublicProduct(any(), any(), any())).thenReturn(Optional.of(detail));
        when(inventoryAvailabilityDirectory.checkAvailability(any(), any(), anyCollection()))
                .thenReturn(Map.of(variantId1, true, variantId2, false));

        StorefrontProductDetailView result = storefrontService.productDetail(store, "product-a");

        verify(inventoryAvailabilityDirectory, times(1)).checkAvailability(any(), any(), anyCollection());
        assertThat(result.variants()).hasSize(2);
        assertThat(result.variants().stream().filter(v -> v.id().equals(variantId1)).findFirst().orElseThrow().inStock())
                .isTrue();
        assertThat(result.variants().stream().filter(v -> v.id().equals(variantId2)).findFirst().orElseThrow().inStock())
                .isFalse();
    }
}
