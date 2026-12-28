package io.github.abdelrahmankhalil.aicommerce.storefront.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deployment-configured base domain for the hosted storefront's {@code
 * <store-slug>.<base-domain>} hostname scheme (ADR 008), bound from {@code
 * storefront.base-domain}. Validated eagerly in the constructor, at configuration-
 * binding time, so a malformed value fails application startup with an {@link
 * IllegalArgumentException} rather than being silently accepted - mirrors {@code
 * tenancy.internal.ReservedStoreSlugProperties}. The value is trimmed, lowercased
 * ({@link Locale#ROOT}), rejected if it contains a port (`:`) or a trailing dot, and
 * every dot-separated label must match the same DNS-label grammar already enforced on
 * {@code Store.slug} itself.
 */
@ConfigurationProperties(prefix = "storefront")
class StorefrontProperties {

    private static final Pattern LABEL_PATTERN = Pattern.compile("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$");

    private final String baseDomain;

    StorefrontProperties(String baseDomain) {
        if (baseDomain == null || baseDomain.trim().isEmpty()) {
            throw new IllegalArgumentException("storefront.base-domain must be configured");
        }

        String candidate = baseDomain.trim().toLowerCase(Locale.ROOT);
        if (candidate.indexOf(':') >= 0) {
            throw new IllegalArgumentException("storefront.base-domain must not contain a port: '" + candidate + "'");
        }
        if (candidate.endsWith(".")) {
            throw new IllegalArgumentException("storefront.base-domain must not have a trailing dot: '" + candidate + "'");
        }

        String[] labels = candidate.split("\\.", -1);
        for (String label : labels) {
            if (!LABEL_PATTERN.matcher(label).matches()) {
                throw new IllegalArgumentException(
                        "storefront.base-domain label is not a valid DNS label: '" + label + "'");
            }
        }

        this.baseDomain = candidate;
    }

    /** The canonical (trimmed, lowercased) configured base domain. */
    String baseDomain() {
        return baseDomain;
    }
}
