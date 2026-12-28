package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

/**
 * An invalid {@code page}/{@code size} query parameter was supplied to a Storefront
 * listing endpoint (negative page, or a size outside the supported range). Mirrors
 * {@code catalog.internal.InvalidPagingParametersException}/{@code
 * inventory.internal.InvalidInventoryPagingParametersException}. Maps to HTTP 400.
 */
public class StorefrontInvalidPagingParametersException extends RuntimeException {

    public StorefrontInvalidPagingParametersException(String message) {
        super(message);
    }
}
