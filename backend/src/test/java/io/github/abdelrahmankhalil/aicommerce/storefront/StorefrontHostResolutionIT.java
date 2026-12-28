package io.github.abdelrahmankhalil.aicommerce.storefront;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Host-derived Store resolution (ADR 008): every unresolvable/malformed/unknown-Store/
 * wrong-base-domain case converges on the same generic 404 - fail-closed, anchored
 * matching only.
 */
class StorefrontHostResolutionIT extends AbstractStorefrontIntegrationTest {

    @Test
    void correctHostResolves() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host A");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void uppercaseHostResolvesCaseInsensitively() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Upper");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, (slug + ".EXAMPLE.TEST").toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void hostWithExplicitPortResolves() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Port");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test:8080"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void exactlyOneTrailingDotResolves() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Dot");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void trailingDotPlusPortResolves() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host DotPort");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test.:8080"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void twoTrailingDotsAreRejected() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host TwoDots");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test.."))
                .andExpect(status().isNotFound());
    }

    @Test
    void extraSubdomainLabelIsRejected() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Extra Label");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "foo." + slug + ".example.test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void maliciousSuffixIsRejected() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Malicious");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test.attacker.com"))
                .andExpect(status().isNotFound());
    }

    @Test
    void bareBaseDomainWithNoLabelIsRejected() throws Exception {
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "example.test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void wrongBaseDomainIsRejected() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Wrong Domain");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".otherdomain.test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void absentHostIsRejected() throws Exception {
        mockMvc.perform(get("/api/storefront"))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void blankHostIsRejected(String blankHost) throws Exception {
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, blankHost))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedPortIsRejected() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Host Bad Port");
        String slug = "store-" + UUID.randomUUID().toString().substring(0, 8);
        createStore(ownerSubject, organizationId, slug, "EGP");

        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, slug + ".example.test:abc"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ipLiteralHostIsRejected() throws Exception {
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "127.0.0.1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownStoreSlugIsRejected() throws Exception {
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "nonexistent-store.example.test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void injectionCharactersAreRejected() throws Exception {
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "evil.com@shop.example.test"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "shop.example.test/../admin"))
                .andExpect(status().isNotFound());
    }

    @Test
    void all404BodiesAreByteIdenticalRegardlessOfCause() throws Exception {
        String absentHostBody = mockMvc.perform(get("/api/storefront"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String unknownSlugBody = mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "nope.example.test"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String wrongDomainBody = mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "shop.other.test"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String malformedBody = mockMvc.perform(get("/api/storefront").header(HttpHeaders.HOST, "shop.example.test.."))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(unknownSlugBody).isEqualTo(absentHostBody);
        org.assertj.core.api.Assertions.assertThat(wrongDomainBody).isEqualTo(absentHostBody);
        org.assertj.core.api.Assertions.assertThat(malformedBody).isEqualTo(absentHostBody);
    }
}
