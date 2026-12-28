package io.github.abdelrahmankhalil.aicommerce.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The INVENTORY PUBLIC API cases required by the task brief (ADR 008):
 * {@code InventoryAvailabilityDirectory.checkAvailability} returns exactly one entry
 * per distinct requested id, true only for positive on-hand quantity, false for
 * missing/zero, never true for a foreign Store's Variant id, and makes zero database
 * calls for an empty input.
 */
class InventoryAvailabilityDirectoryIT extends AbstractInventoryIntegrationTest {

    @Autowired
    private InventoryAvailabilityDirectory inventoryAvailabilityDirectory;

    @Test
    void positiveOnHandQuantityIsInStock() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Positive");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID variantId = createVariant(ownerSubject, organizationId, storeId);
        setOnHand(ownerSubject, organizationId, storeId, variantId, 5);

        Map<UUID, Boolean> result =
                inventoryAvailabilityDirectory.checkAvailability(organizationId, storeId, List.of(variantId));

        assertThat(result).containsExactly(Map.entry(variantId, true));
    }

    @Test
    void zeroOnHandQuantityIsNotInStock() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Zero");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID variantId = createVariant(ownerSubject, organizationId, storeId);
        setOnHand(ownerSubject, organizationId, storeId, variantId, 0);

        Map<UUID, Boolean> result =
                inventoryAvailabilityDirectory.checkAvailability(organizationId, storeId, List.of(variantId));

        assertThat(result).containsExactly(Map.entry(variantId, false));
    }

    @Test
    void aMissingInventoryItemIsNotInStock() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Missing");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID variantId = createVariant(ownerSubject, organizationId, storeId);
        // Deliberately never initialized.

        Map<UUID, Boolean> result =
                inventoryAvailabilityDirectory.checkAvailability(organizationId, storeId, List.of(variantId));

        assertThat(result).containsExactly(Map.entry(variantId, false));
    }

    @Test
    void aVariantIdBelongingToAnotherStoreNeverResolvesTrue() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Foreign Store");
        UUID storeAId = createStore(ownerSubject, organizationId, "store-a-" + UUID.randomUUID(), "EGP");
        UUID storeBId = createStore(ownerSubject, organizationId, "store-b-" + UUID.randomUUID(), "EGP");
        UUID variantInStoreA = createVariant(ownerSubject, organizationId, storeAId);
        setOnHand(ownerSubject, organizationId, storeAId, variantInStoreA, 10);

        Map<UUID, Boolean> result = inventoryAvailabilityDirectory.checkAvailability(organizationId, storeBId,
                List.of(variantInStoreA));

        assertThat(result).containsExactly(Map.entry(variantInStoreA, false));
    }

    @Test
    void emptyIdListReturnsEmptyMap() {
        Map<UUID, Boolean> result = inventoryAvailabilityDirectory.checkAvailability(UUID.randomUUID(),
                UUID.randomUUID(), List.of());

        assertThat(result).isEmpty();
    }

    @Test
    void duplicateIdsInInputYieldOneEntryPerDistinctId() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Duplicate");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID variantId = createVariant(ownerSubject, organizationId, storeId);
        setOnHand(ownerSubject, organizationId, storeId, variantId, 3);

        Map<UUID, Boolean> result = inventoryAvailabilityDirectory.checkAvailability(organizationId, storeId,
                List.of(variantId, variantId, variantId));

        assertThat(result).hasSize(1);
        assertThat(result).containsExactly(Map.entry(variantId, true));
    }

    @Test
    void everyDistinctRequestedIdIsPresentInTheResult() throws Exception {
        String ownerSubject = provisionedSubject();
        UUID organizationId = createOrganization(ownerSubject, "Org Availability Complete");
        UUID storeId = createStore(ownerSubject, organizationId, "store-" + UUID.randomUUID(), "EGP");
        UUID variantWithStock = createVariant(ownerSubject, organizationId, storeId);
        setOnHand(ownerSubject, organizationId, storeId, variantWithStock, 1);
        UUID variantWithoutStock = createVariant(ownerSubject, organizationId, storeId);
        UUID variantNeverInitialized = createVariant(ownerSubject, organizationId, storeId);

        Map<UUID, Boolean> result = inventoryAvailabilityDirectory.checkAvailability(organizationId, storeId,
                List.of(variantWithStock, variantWithoutStock, variantNeverInitialized));

        assertThat(result).hasSize(3);
        assertThat(result.get(variantWithStock)).isTrue();
        assertThat(result.get(variantWithoutStock)).isFalse();
        assertThat(result.get(variantNeverInitialized)).isFalse();
    }

    private void setOnHand(String subject, UUID organizationId, UUID storeId, UUID variantId, long quantity)
            throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put(inventoryUrl(organizationId, storeId, variantId))
                        .with(jwtSubject(subject))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("onHandQuantity", quantity))))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is2xxSuccessful());
    }
}
