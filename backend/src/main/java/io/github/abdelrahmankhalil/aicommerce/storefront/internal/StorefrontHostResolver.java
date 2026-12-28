package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import io.github.abdelrahmankhalil.aicommerce.tenancy.StoreDirectory;
import io.github.abdelrahmankhalil.aicommerce.tenancy.StoreSummary;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Host-derived Store resolution (ADR 008): a public hostname resolves as exactly
 * {@code <store-slug>.<configured-base-domain>}, matched by a single anchored
 * pattern - never {@code contains}/{@code endsWith}/substring-suffix matching - so an
 * extra label, a malicious suffix, or the wrong base domain are all rejected by the
 * same mechanism. Fail-closed: every unresolvable/malformed/unknown-Store case
 * converges on the same {@link StorefrontNotFoundException}, so a caller can never
 * distinguish the cause.
 * <p>
 * Deliberately does not parse the Host value as a URI/URL - manual String operations
 * only. A single whitelist of allowed characters defeats userinfo/path/scheme/CRLF
 * injection without a URI parser ever treating {@code @}/{@code /}/{@code #} as
 * structural delimiters rather than rejecting them outright.
 */
@Component
@EnableConfigurationProperties(StorefrontProperties.class)
class StorefrontHostResolver {

    /**
     * Rejects any character outside this whitelist, and any whitespace/control
     * character - letters, digits, {@code .}, {@code :}, and {@code -} are the only
     * characters a legitimate {@code Host} header value ever needs.
     */
    private static final Pattern ALLOWED_CHARACTERS = Pattern.compile("^[A-Za-z0-9.:-]+$");

    private final StoreDirectory storeDirectory;
    private final Pattern hostPattern;

    StorefrontHostResolver(StoreDirectory storeDirectory, StorefrontProperties properties) {
        this.storeDirectory = storeDirectory;
        this.hostPattern = Pattern.compile(
                "^([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)\\." + Pattern.quote(properties.baseDomain()) + "$");
    }

    /**
     * Resolves the public Host header value to its authoritative Store scope.
     * Throws {@link StorefrontNotFoundException} uniformly for every failure case -
     * malformed input, injection attempt, wrong/unknown base domain, or an unknown
     * Store slug.
     */
    StoreSummary resolve(String rawHostHeaderValue) {
        String slug = extractStoreSlug(rawHostHeaderValue);
        return storeDirectory.findBySlug(slug).orElseThrow(StorefrontNotFoundException::new);
    }

    private String extractStoreSlug(String rawHostHeaderValue) {
        if (rawHostHeaderValue == null || rawHostHeaderValue.isBlank()) {
            throw new StorefrontNotFoundException();
        }
        if (!ALLOWED_CHARACTERS.matcher(rawHostHeaderValue).matches()) {
            throw new StorefrontNotFoundException();
        }

        String host = rawHostHeaderValue;

        // Split off an optional trailing :port using the LAST colon only.
        int lastColon = host.lastIndexOf(':');
        if (lastColon >= 0) {
            String portPart = host.substring(lastColon + 1);
            if (!portPart.matches("\\d{1,5}")) {
                throw new StorefrontNotFoundException();
            }
            host = host.substring(0, lastColon);
        }
        // Any remaining colon (e.g. an IPv6/bracket form) is rejected outright - no
        // legitimate storefront Host is ever an IP literal.
        if (host.indexOf(':') >= 0) {
            throw new StorefrontNotFoundException();
        }

        // Exactly one trailing DNS root dot is accepted and stripped; two or more
        // trailing dots are rejected.
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
            if (host.endsWith(".")) {
                throw new StorefrontNotFoundException();
            }
        }

        host = host.toLowerCase(Locale.ROOT);

        Matcher matcher = hostPattern.matcher(host);
        if (!matcher.matches()) {
            throw new StorefrontNotFoundException();
        }
        return matcher.group(1);
    }
}
