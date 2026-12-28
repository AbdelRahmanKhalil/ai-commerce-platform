package io.github.abdelrahmankhalil.aicommerce.storefront.web;

import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontInvalidPagingParametersException;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontNotFoundException;
import io.github.abdelrahmankhalil.aicommerce.storefront.internal.StorefrontProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * ProblemDetail mapping for this module's own exceptions, kept inside {@code
 * storefront} rather than the shared {@code support} module's global handler -
 * mirrors {@code catalog.web.CatalogExceptionHandler}/{@code
 * inventory.web.InventoryExceptionHandler}. {@link StorefrontNotFoundException} (host
 * resolution failure - malformed, injection, unknown base domain, unknown Store slug)
 * and {@link StorefrontProductNotFoundException} (no publicly visible Product for a
 * slug) map to byte-for-byte identical generic 404 ProblemDetail bodies - a caller
 * must never be able to distinguish "malformed Host" from "unknown Store" from
 * "hidden/nonexistent Product" (ADR 008's fail-closed requirement).
 */
@RestControllerAdvice
class StorefrontExceptionHandler {

    @ExceptionHandler({StorefrontNotFoundException.class, StorefrontProductNotFoundException.class})
    ResponseEntity<ProblemDetail> handleNotFound(RuntimeException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Not found");
        problem.setTitle("Not found");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(StorefrontInvalidPagingParametersException.class)
    ResponseEntity<ProblemDetail> handleInvalidPaging(StorefrontInvalidPagingParametersException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid paging parameters");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }
}
