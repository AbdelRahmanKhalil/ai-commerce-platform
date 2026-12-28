package io.github.abdelrahmankhalil.aicommerce.storefront.web;

import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontCategory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontImageRef;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontBootstrap;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontProductCard;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontProductDetailView;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontProductPage;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontService;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontVariantView;
import io.github.abdelrahmankhalil.aicommerce.tenancy.StoreSummary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Anonymous public storefront read endpoints (ADR 008). Every method resolves the
 * Store from the literal inbound {@code Host} header only - never {@code
 * X-Forwarded-Host}/{@code Forwarded}, never {@code request.getServerName()} - and
 * accepts no {@code organizationId}/{@code storeId} from the browser. Uses plain
 * {@code @GetMapping} and relies on Spring MVC's standard implicit HEAD-from-GET
 * handling rather than an explicit {@code method = {GET, HEAD}} list - see {@code
 * StorefrontSecurityIT} for the test proving this end-to-end, and {@code
 * support.security.ResourceServerConfig} for the matching security carve-out.
 */
@RestController
@RequestMapping("/api/storefront")
class StorefrontController {

    private final StorefrontService storefrontService;

    StorefrontController(StorefrontService storefrontService) {
        this.storefrontService = storefrontService;
    }

    @GetMapping
    ResponseEntity<BootstrapResponse> bootstrap(@RequestHeader(value = HttpHeaders.HOST, required = false) String host) {
        StoreSummary store = storefrontService.resolveStore(host);
        StorefrontBootstrap bootstrap = storefrontService.bootstrap(store);
        return ResponseEntity.ok(new BootstrapResponse(bootstrap.name(), bootstrap.slug(), bootstrap.currencyCode()));
    }

    @GetMapping("/categories")
    ResponseEntity<CategoriesResponse> categories(
            @RequestHeader(value = HttpHeaders.HOST, required = false) String host) {
        StoreSummary store = storefrontService.resolveStore(host);
        List<CategoryResponse> categories = storefrontService.categories(store).stream()
                .map(StorefrontController::toCategoryResponse)
                .toList();
        return ResponseEntity.ok(new CategoriesResponse(categories));
    }

    @GetMapping("/products")
    ResponseEntity<ProductsResponse> products(@RequestHeader(value = HttpHeaders.HOST, required = false) String host,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(name = "category", required = false) String categorySlug) {
        StoreSummary store = storefrontService.resolveStore(host);
        StorefrontProductPage result = storefrontService.products(store, categorySlug, page, size);
        List<ProductSummaryResponse> content = result.content().stream()
                .map(StorefrontController::toProductSummaryResponse)
                .toList();
        return ResponseEntity.ok(
                new ProductsResponse(content, result.page(), result.size(), result.totalElements(), result.totalPages()));
    }

    @GetMapping("/products/{productSlug}")
    ResponseEntity<ProductDetailResponse> productDetail(
            @RequestHeader(value = HttpHeaders.HOST, required = false) String host, @PathVariable String productSlug) {
        StoreSummary store = storefrontService.resolveStore(host);
        StorefrontProductDetailView detail = storefrontService.productDetail(store, productSlug);
        return ResponseEntity.ok(toProductDetailResponse(detail));
    }

    private static CategoryResponse toCategoryResponse(StorefrontCategory category) {
        return new CategoryResponse(category.slug(), category.name());
    }

    private static ProductSummaryResponse toProductSummaryResponse(StorefrontProductCard card) {
        ImageResponse primaryImage = toImageResponse(card.primaryImage());
        PriceResponse price = new PriceResponse(card.priceMin(), card.priceMax(), card.currencyCode());
        return new ProductSummaryResponse(card.slug(), card.title(), primaryImage, price, card.inStock());
    }

    private static ProductDetailResponse toProductDetailResponse(StorefrontProductDetailView detail) {
        List<ImageResponse> images = detail.images().stream()
                .map(StorefrontController::toImageResponse)
                .toList();
        List<VariantResponse> variants = detail.variants().stream()
                .map(StorefrontController::toVariantResponse)
                .toList();
        return new ProductDetailResponse(detail.slug(), detail.title(), detail.description(), images, variants);
    }

    private static VariantResponse toVariantResponse(StorefrontVariantView variant) {
        return new VariantResponse(variant.id(), variant.attributes(), variant.price(), variant.inStock());
    }

    private static ImageResponse toImageResponse(StorefrontImageRef image) {
        return image == null ? null : new ImageResponse(image.url(), image.altText());
    }

    record BootstrapResponse(String name, String slug, String currencyCode) {
    }

    record CategoryResponse(String slug, String name) {
    }

    record CategoriesResponse(List<CategoryResponse> categories) {
    }

    record ImageResponse(String url, String altText) {
    }

    record PriceResponse(BigDecimal min, BigDecimal max, String currencyCode) {
    }

    record ProductSummaryResponse(String slug, String title, ImageResponse primaryImage, PriceResponse price,
                                    boolean inStock) {
    }

    record ProductsResponse(List<ProductSummaryResponse> content, int page, int size, long totalElements,
                              int totalPages) {
    }

    record VariantResponse(UUID id, Map<String, String> attributes, BigDecimal price, boolean inStock) {
    }

    record ProductDetailResponse(String slug, String title, String description, List<ImageResponse> images,
                                   List<VariantResponse> variants) {
    }
}
