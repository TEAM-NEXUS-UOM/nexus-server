package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.warehouse.dto.ReceivedStockLine;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Status changes on a dispatch allocation (the goods the warehouse set aside for one agency). */
@Service
public class DispatchAllocationService {

    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final DispatchAllocationItemRepository dispatchAllocationItemRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;

    public DispatchAllocationService(
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository,
            AgencyOrderItemRepository agencyOrderItemRepository
    ) {
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
    }

    /**
     * Records what the agency received and marks the allocation DELIVERED.
     *
     * @param receivedQtyByItemId received quantity per allocation item; an item not in the map
     *                            counts as fully received (received = loaded)
     * @return one line per item with its product and received quantity, for the agency's stock
     */
    @Transactional
    public List<ReceivedStockLine> markDelivered(
            UUID allocationId,
            UUID agencyId,
            Map<UUID, Integer> receivedQtyByItemId
    ) {
        DispatchAllocation allocation = dispatchAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));

        if (!agencyId.equals(allocation.getAgencyId())) {
            throw new AccessDeniedException("Dispatch allocation belongs to another agency");
        }
        if (allocation.getStatus() != DispatchAllocationStatus.PICKED_UP) {
            throw new ConflictException("Allocation is " + allocation.getStatus() + " and cannot be delivered");
        }

        List<DispatchAllocationItem> items = dispatchAllocationItemRepository.findByDispatchAllocationId(allocationId);
        rejectUnknownItems(items, receivedQtyByItemId);

        List<ReceivedStockLine> receivedLines = new ArrayList<>();
        for (DispatchAllocationItem item : items) {
            int loadedQty = ensureLoadedQty(item);
            int receivedQty = receivedQtyByItemId.getOrDefault(item.getAllocationItemId(), loadedQty);

            if (receivedQty > loadedQty) {
                throw new BadRequestException(
                        "Received quantity " + receivedQty + " is more than the loaded quantity " + loadedQty
                );
            }
            item.setReceivedQty(receivedQty);
            receivedLines.add(new ReceivedStockLine(findProductId(item), receivedQty));
        }

        allocation.setStatus(DispatchAllocationStatus.DELIVERED);
        return receivedLines;
    }

    /** Every item id the client sent must belong to this allocation. */
    private void rejectUnknownItems(List<DispatchAllocationItem> items, Map<UUID, Integer> receivedQtyByItemId) {
        Set<UUID> allocationItemIds = items.stream()
                .map(DispatchAllocationItem::getAllocationItemId)
                .collect(Collectors.toSet());

        for (UUID itemId : receivedQtyByItemId.keySet()) {
            if (!allocationItemIds.contains(itemId)) {
                throw new BadRequestException("Item " + itemId + " is not part of this allocation");
            }
        }
    }

    /**
     * received_qty needs loaded_qty (ck_dispatch_allocation_item_qty). If the pickup step did not
     * record a loaded quantity, the full allocated quantity is taken as loaded.
     */
    private int ensureLoadedQty(DispatchAllocationItem item) {
        if (item.getLoadedQty() == null) {
            item.setLoadedQty(item.getAllocatedQty());
        }
        return item.getLoadedQty();
    }

    private UUID findProductId(DispatchAllocationItem item) {
        return agencyOrderItemRepository.findById(item.getOrderItemId())
                .map(orderItem -> orderItem.getProduct().getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found for allocation item"));
    }
}
