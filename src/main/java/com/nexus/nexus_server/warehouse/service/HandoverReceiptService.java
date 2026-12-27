package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverItemResponse;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.service.HandoverService;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.HandoverReceivedResponse;
import com.nexus.nexus_server.warehouse.dto.ReceiveHandoverRequest;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.enums.DispatchScheduleStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The warehouse admin receives a handover from the manufacturer and plans the pickups:
 * the handover becomes RECEIVED, one dispatch schedule is made, and every agency order in
 * the handover gets a PENDING allocation that the agency can then review.
 */
@Service
public class HandoverReceiptService {

    private final HandoverService handoverService;
    private final WarehouseAdminRepository warehouseAdminRepository;
    private final DispatchScheduleRepository dispatchScheduleRepository;
    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final DispatchAllocationItemRepository dispatchAllocationItemRepository;

    public HandoverReceiptService(
            HandoverService handoverService,
            WarehouseAdminRepository warehouseAdminRepository,
            DispatchScheduleRepository dispatchScheduleRepository,
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository
    ) {
        this.handoverService = handoverService;
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.dispatchScheduleRepository = dispatchScheduleRepository;
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
    }

    /** One transaction: handover → RECEIVED, a PUBLISHED schedule, and a PENDING allocation for each order. */
    @Transactional
    public HandoverReceivedResponse receiveHandover(
            UUID handoverId,
            ReceiveHandoverRequest request,
            CustomUserDetails user
    ) {
        // dispatch_schedule.created_by and warehouse_handover.received_by must be a warehouse admin
        WarehouseAdmin admin = warehouseAdminRepository.findById(user.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Only a warehouse admin can receive handovers"));
        requireValidPickupPlan(request);

        HandoverResponse handover = handoverService.markReceived(handoverId, admin.getWarehouseId(), admin.getUserId());

        // Items grouped per order, in the order they were sent
        Map<UUID, List<HandoverItemResponse>> itemsByOrder = handover.items().stream()
                .collect(Collectors.groupingBy(HandoverItemResponse::orderId, LinkedHashMap::new, Collectors.toList()));
        requireNoExistingAllocation(itemsByOrder.keySet());

        DispatchSchedule schedule = new DispatchSchedule();
        schedule.setHandoverId(handoverId);
        schedule.setWarehouseId(admin.getWarehouseId());
        schedule.setScheduledDate(request.scheduledDate());
        schedule.setCreatedBy(admin.getUserId());
        schedule.setStatus(DispatchScheduleStatus.PUBLISHED);
        dispatchScheduleRepository.save(schedule);

        List<UUID> allocationIds = new ArrayList<>();
        itemsByOrder.forEach((orderId, lines) -> {
            DispatchAllocation allocation = newAllocation(schedule, orderId, lines.get(0).agencyId(), request);
            dispatchAllocationRepository.save(allocation);
            dispatchAllocationItemRepository.saveAll(
                    lines.stream().map(line -> newAllocationItem(allocation, line)).toList());
            allocationIds.add(allocation.getDispatchAllocationId());
        });

        return new HandoverReceivedResponse(handover, schedule.getScheduleId(), allocationIds);
    }

    /** The day must not be in the past and the pickup time must fall on that day (Sri Lanka time). */
    private void requireValidPickupPlan(ReceiveHandoverRequest request) {
        if (request.scheduledDate().isBefore(AppTime.today())) {
            throw new BadRequestException("scheduledDate cannot be in the past");
        }
        if (!AppTime.toBusinessDate(request.pickupScheduledAt()).equals(request.scheduledDate())) {
            throw new BadRequestException("pickupScheduledAt must be on the scheduledDate");
        }
    }

    /** An order has at most one allocation, so an order that already has one cannot be received again. */
    private void requireNoExistingAllocation(Set<UUID> orderIds) {
        Set<UUID> alreadyAllocated = dispatchAllocationRepository.findOrderIdsWithAllocation(orderIds).stream()
                .collect(Collectors.toSet());
        if (!alreadyAllocated.isEmpty()) {
            throw new ConflictException("Order " + alreadyAllocated.iterator().next() + " already has a dispatch allocation");
        }
    }

    private DispatchAllocation newAllocation(
            DispatchSchedule schedule, UUID orderId, UUID agencyId, ReceiveHandoverRequest request
    ) {
        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setScheduleId(schedule.getScheduleId());
        allocation.setOrderId(orderId);
        allocation.setAgencyId(agencyId);
        allocation.setPickupScheduledAt(request.pickupScheduledAt());
        allocation.setLoadingBay(request.loadingBay());
        allocation.setStatus(DispatchAllocationStatus.PENDING);
        return allocation;
    }

    private DispatchAllocationItem newAllocationItem(DispatchAllocation allocation, HandoverItemResponse line) {
        DispatchAllocationItem item = new DispatchAllocationItem();
        item.setDispatchAllocationId(allocation.getDispatchAllocationId());
        item.setOrderItemId(line.orderItemId());
        item.setAllocatedQty(line.quantity());
        return item;
    }
}
