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
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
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
    private final DispatchScheduleRepository dispatchScheduleRepository;

    /** Allocations the warehouse may load onto a lorry: the agency has accepted them. */
    private static final Set<DispatchAllocationStatus> LOADABLE_STATUSES = EnumSet.of(
            DispatchAllocationStatus.ACCEPTED,
            DispatchAllocationStatus.READY_FOR_PICKUP
    );

    /** Results of an agency review that change the allocation status. */
    private static final Set<DispatchAllocationStatus> REVIEW_RESULTS = EnumSet.of(
            DispatchAllocationStatus.ACCEPTED,
            DispatchAllocationStatus.REJECTED
    );

    public DispatchAllocationService(
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            DispatchScheduleRepository dispatchScheduleRepository
    ) {
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.dispatchScheduleRepository = dispatchScheduleRepository;
    }

    /** Which of these orders already have an allocation (so they cannot be received again). */
    @Transactional(readOnly = true)
    public Set<UUID> findOrderIdsWithAllocation(Collection<UUID> orderIds) {
        if (orderIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(dispatchAllocationRepository.findOrderIdsWithAllocation(orderIds));
    }

    /**
     * Applies the agency's review: a PENDING allocation becomes ACCEPTED or REJECTED.
     * Called by the agency module (AgencyAllocationService).
     */
    @Transactional
    public void applyAgencyReview(UUID allocationId, DispatchAllocationStatus result) {
        if (!REVIEW_RESULTS.contains(result)) {
            throw new BadRequestException("A review can only accept or reject an allocation");
        }
        DispatchAllocation allocation = dispatchAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));
        if (allocation.getStatus() != DispatchAllocationStatus.PENDING) {
            throw new ConflictException("Allocation is " + allocation.getStatus() + " and was already reviewed");
        }
        allocation.setStatus(result);
    }

    /**
     * Records what was loaded onto the agency lorry and marks the allocation PICKED_UP.
     * Only the warehouse that owns the allocation can do this, and only after the agency accepted it.
     *
     * @param loadedQtyByItemId loaded quantity per item; an item not in the map is fully loaded
     * @return the agency order the allocation belongs to
     */
    @Transactional
    public UUID markPickedUp(UUID allocationId, UUID warehouseId, Map<UUID, Integer> loadedQtyByItemId) {
        DispatchAllocation allocation = dispatchAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));

        UUID allocationWarehouseId = dispatchScheduleRepository.findById(allocation.getScheduleId())
                .map(schedule -> schedule.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch schedule not found"));
        if (!warehouseId.equals(allocationWarehouseId)) {
            throw new AccessDeniedException("Dispatch allocation belongs to another warehouse");
        }
        if (!LOADABLE_STATUSES.contains(allocation.getStatus())) {
            throw new ConflictException("Allocation is " + allocation.getStatus()
                    + "; the agency must accept it before pickup");
        }

        if ("RETURNED".equals(allocation.getDispatchReviewStatus())) {
            throw new ConflictException("The dispatch review returned this order; it cannot leave yet");
        }

        List<DispatchAllocationItem> items = dispatchAllocationItemRepository.findByDispatchAllocationId(allocationId);
        rejectUnknownItems(items, loadedQtyByItemId);
        for (DispatchAllocationItem item : items) {
            int savedQty = item.getLoadedQty() != null ? item.getLoadedQty() : item.getAllocatedQty();
            int loadedQty = loadedQtyByItemId.getOrDefault(item.getAllocationItemId(), savedQty);
            if (loadedQty > item.getAllocatedQty()) {
                throw new BadRequestException(
                        "Loaded quantity " + loadedQty + " is more than the allocated quantity " + item.getAllocatedQty());
            }
            item.setLoadedQty(loadedQty);
        }

        allocation.setStatus(DispatchAllocationStatus.PICKED_UP);
        return allocation.getOrderId();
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
    private void rejectUnknownItems(List<DispatchAllocationItem> items, Map<UUID, Integer> qtyByItemId) {
        Set<UUID> allocationItemIds = items.stream()
                .map(DispatchAllocationItem::getAllocationItemId)
                .collect(Collectors.toSet());

        for (UUID itemId : qtyByItemId.keySet()) {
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
