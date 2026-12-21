package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.warehouse.dto.ReceivedStockLine;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatchAllocationServiceTest {

    private static final UUID AGENCY_ID = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();
    private static final UUID ITEM_ID = UUID.randomUUID();
    private static final UUID ORDER_ITEM_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();

    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private DispatchAllocationItemRepository dispatchAllocationItemRepository;
    @Mock private AgencyOrderItemRepository agencyOrderItemRepository;

    @InjectMocks private DispatchAllocationService service;

    @Test
    void markDelivered_noQuantitiesSent_receivesEverythingLoaded() {
        DispatchAllocation allocation = allocation(DispatchAllocationStatus.PICKED_UP);
        DispatchAllocationItem item = item(50, 48);
        givenAllocation(allocation, item);
        givenProduct();

        List<ReceivedStockLine> lines = service.markDelivered(ALLOCATION_ID, AGENCY_ID, Map.of());

        assertEquals(48, item.getReceivedQty());
        assertEquals(new ReceivedStockLine(PRODUCT_ID, 48), lines.get(0));
        assertEquals(DispatchAllocationStatus.DELIVERED, allocation.getStatus());
    }

    @Test
    void markDelivered_loadedQtyMissing_usesAllocatedQty() {
        DispatchAllocationItem item = item(50, null);
        givenAllocation(allocation(DispatchAllocationStatus.PICKED_UP), item);
        givenProduct();

        service.markDelivered(ALLOCATION_ID, AGENCY_ID, Map.of());

        assertEquals(50, item.getLoadedQty());
        assertEquals(50, item.getReceivedQty());
    }

    @Test
    void markDelivered_receivedMoreThanLoaded_throwsBadRequest() {
        givenAllocation(allocation(DispatchAllocationStatus.PICKED_UP), item(50, 48));

        assertThrows(BadRequestException.class,
                () -> service.markDelivered(ALLOCATION_ID, AGENCY_ID, Map.of(ITEM_ID, 49)));
    }

    @Test
    void markDelivered_notPickedUp_throwsConflict() {
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(DispatchAllocationStatus.PENDING)));

        assertThrows(ConflictException.class,
                () -> service.markDelivered(ALLOCATION_ID, AGENCY_ID, Map.of()));
    }

    // ---------- helpers ----------

    private void givenAllocation(DispatchAllocation allocation, DispatchAllocationItem item) {
        when(dispatchAllocationRepository.findById(ALLOCATION_ID)).thenReturn(Optional.of(allocation));
        when(dispatchAllocationItemRepository.findByDispatchAllocationId(ALLOCATION_ID)).thenReturn(List.of(item));
    }

    private void givenProduct() {
        Product product = new Product();
        product.setProductId(PRODUCT_ID);
        AgencyOrderItem orderItem = new AgencyOrderItem();
        orderItem.setProduct(product);
        when(agencyOrderItemRepository.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(orderItem));
    }

    private DispatchAllocation allocation(DispatchAllocationStatus status) {
        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setDispatchAllocationId(ALLOCATION_ID);
        allocation.setAgencyId(AGENCY_ID);
        allocation.setStatus(status);
        return allocation;
    }

    private DispatchAllocationItem item(int allocatedQty, Integer loadedQty) {
        DispatchAllocationItem item = new DispatchAllocationItem();
        item.setAllocationItemId(ITEM_ID);
        item.setDispatchAllocationId(ALLOCATION_ID);
        item.setOrderItemId(ORDER_ITEM_ID);
        item.setAllocatedQty(allocatedQty);
        item.setLoadedQty(loadedQty);
        return item;
    }
}
