package io.github.abdelrahmankhalil.aicommerce.catalog.internal;

import io.github.abdelrahmankhalil.aicommerce.catalog.CatalogStorefrontDirectory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontCategory;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontImageRef;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontProductSummary;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantDetail;
import io.github.abdelrahmankhalil.aicommerce.catalog.StorefrontVariantRef;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Single responsibility: Catalog's implementation of its own public
 * {@link CatalogStorefrontDirectory} API (ADR 008). Enforces public visibility
 * ({@code status == ACTIVE} and at least one {@code ACTIVE} Variant) in every
 * projection, rather than merely reporting raw lifecycle state to the caller.
 * <p>
 * {@link #listPublicProducts} is deliberately bounded to a handful of queries per
 * page regardless of page size: one paged visibility query (SELECT + Spring Data's
 * derived COUNT, no join-fetch), then one batch Variant query and one batch Image
 * query for that page's Products, grouped by productId in memory - never a
 * per-Product query.
 */
@Service
class CatalogStorefrontDirectoryService implements CatalogStorefrontDirectory {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final CategoryRepository categoryRepository;

    CatalogStorefrontDirectoryService(ProductRepository productRepository, ProductVariantRepository variantRepository,
                                       ProductImageRepository imageRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.imageRepository = imageRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StorefrontCategory> listPublicCategories(UUID organizationId, UUID storeId) {
        return categoryRepository.findPubliclyVisible(storeId, organizationId, ProductStatus.ACTIVE, VariantStatus.ACTIVE)
                .stream()
                .map(category -> new StorefrontCategory(category.getSlug(), category.getName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StorefrontProductSummary> listPublicProducts(UUID organizationId, UUID storeId, String categorySlug,
                                                               Pageable pageable) {
        Page<Product> products;
        if (categorySlug != null) {
            Optional<Category> category =
                    categoryRepository.findByStoreIdAndOrganizationIdAndSlug(storeId, organizationId, categorySlug);
            if (category.isEmpty()) {
                // An unknown category filter is not an error - a filter parameter that
                // matches nothing is simply an empty result (ADR 008).
                return Page.empty(pageable);
            }
            products = productRepository.findPubliclyVisibleByCategory(storeId, organizationId, ProductStatus.ACTIVE,
                    VariantStatus.ACTIVE, category.get().getId(), pageable);
        } else {
            products = productRepository.findPubliclyVisible(storeId, organizationId, ProductStatus.ACTIVE,
                    VariantStatus.ACTIVE, pageable);
        }

        List<UUID> productIds = products.getContent().stream().map(Product::getId).toList();

        Map<UUID, List<ProductVariant>> variantsByProduct = productIds.isEmpty() ? Map.of()
                : variantRepository
                        .findByProductIdInAndStoreIdAndOrganizationIdAndStatusOrderByCreatedAtAscIdAsc(productIds,
                                storeId, organizationId, VariantStatus.ACTIVE)
                        .stream()
                        .collect(Collectors.groupingBy(ProductVariant::getProductId, LinkedHashMap::new, Collectors.toList()));

        Map<UUID, List<ProductImage>> imagesByProduct = productIds.isEmpty() ? Map.of()
                : imageRepository
                        .findByProductIdInAndStoreIdAndOrganizationIdOrderByPositionAsc(productIds, storeId, organizationId)
                        .stream()
                        .collect(Collectors.groupingBy(ProductImage::getProductId, LinkedHashMap::new, Collectors.toList()));

        return products.map(product -> toSummary(product, variantsByProduct.getOrDefault(product.getId(), List.of()),
                imagesByProduct.getOrDefault(product.getId(), List.of())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StorefrontProductDetail> findPublicProduct(UUID organizationId, UUID storeId, String productSlug) {
        Optional<Product> maybeProduct = productRepository.findByStoreIdAndOrganizationIdAndSlugAndStatus(storeId,
                organizationId, productSlug, ProductStatus.ACTIVE);
        if (maybeProduct.isEmpty()) {
            return Optional.empty();
        }
        Product product = maybeProduct.get();

        List<ProductVariant> variants = variantRepository
                .findByProductIdAndStoreIdAndOrganizationIdAndStatusOrderByCreatedAtAscIdAsc(product.getId(), storeId,
                        organizationId, VariantStatus.ACTIVE);
        if (variants.isEmpty()) {
            // An ACTIVE Product with zero ACTIVE Variants is hidden (ADR 008).
            return Optional.empty();
        }

        List<ProductImage> images = imageRepository
                .findByProductIdAndStoreIdAndOrganizationIdOrderByPositionAsc(product.getId(), storeId, organizationId);

        List<StorefrontVariantDetail> variantDetails = variants.stream()
                .map(variant -> new StorefrontVariantDetail(variant.getId(), variant.getAttributes(), variant.getPrice()))
                .toList();
        List<StorefrontImageRef> imageRefs = images.stream()
                .map(image -> new StorefrontImageRef(image.getUrl(), image.getAltText()))
                .toList();

        return Optional.of(new StorefrontProductDetail(product.getSlug(), product.getTitle(), product.getDescription(),
                imageRefs, variantDetails));
    }

    private static StorefrontProductSummary toSummary(Product product, List<ProductVariant> variants,
                                                        List<ProductImage> images) {
        List<StorefrontVariantRef> variantRefs = variants.stream()
                .map(variant -> new StorefrontVariantRef(variant.getId(), variant.getPrice()))
                .toList();
        StorefrontImageRef primaryImage =
                images.isEmpty() ? null : new StorefrontImageRef(images.get(0).getUrl(), images.get(0).getAltText());
        return new StorefrontProductSummary(product.getSlug(), product.getTitle(), primaryImage, variantRefs);
    }
}
