package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * A single Variant on a public Product detail page (ADR 008), composed by {@link
 * StorefrontService} from Catalog's {@code StorefrontVariantDetail} plus Inventory's
 * own batch availability result for this Variant's id.
 */
public record StorefrontVariantView(UUID id, Map<String, String> attributes, BigDecimal price, boolean inStock) {
}
