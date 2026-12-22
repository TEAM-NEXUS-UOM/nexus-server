package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.service.OrderAllocationService;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest.AllocationLine;
import com.nexus.nexus_server.warehouse.dto.WarehouseAllocationResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The warehouse admin sets the goods of one agency order aside, ready for the agency to review. */
@Service
public class WarehouseFlowService {

    private final WarehouseAdminRepository warehouseAdminRepository;
    private final DispatchScheduleRepository dispatchScheduleRepository;
    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final DispatchAllocationItemRepository dispatchAllocationItemRepository;
    private final OrderAllocationService orderAllocationService;

    public WarehouseFlowService(
            WarehouseAdminRepository warehouseAdminRepository,
            DispatchScheduleRepository dispatchScheduleRepository,
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository,
            OrderAllocationService orderAllocationService
    ) {
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.dispatchScheduleRepository = dispatchScheduleRepository;
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
        this.orderAllocationService = orderAllocationService;
    }

    /** One transaction: a PENDING allocation with its items, and the allocated quantities on the order. */
    @Transactional
    public WarehouseAllocationResponse createAllocation(
            CreateWarehouseAllocationRequest request,
            CustomUserDetails user
    ) {
        WarehouseAdmin admin = warehouseAdminRepository.findById(user.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Only a warehouse admin can create allocations"));
        DispatchSchedule schedule = dispatchScheduleRepository.findById(request.scheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch schedule not found"));
        if (!admin.getWarehouseId().equals(schedule.getWarehouseId())) {
            throw new AccessDeniedException("Dispatch schedule belongs to another warehouse");
        }

        Map<UUID, Integer> qtyByOrderItemId = toQtyMap(request.items());
        requireNoExistingAllocation(request.orderId());
        orderAllocationService.recordAllocatedQuantities(
                schedule.getHandoverId(), request.orderId(), request.agencyId(), qtyByOrderItemId);

        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setScheduleId(schedule.getScheduleId());
        allocation.setOrderId(request.orderId());
        allocation.setAgencyId(request.agencyId());
        allocation.setPickupScheduledAt(request.pickupScheduledAt());
        allocation.setLoadingBay(request.loadingBay());
        allocation.setNotes(request.notes());
        allocation.setStatus(DispatchAllocationStatus.PENDING);
        dispatchAllocationRepository.save(allocation);

        List<DispatchAllocationItem> items = qtyByOrderItemId.entrySet().stream()
                .map(line -> newItem(allocation, line.getKey(), line.getValue()))
                .toList();
        dispatchAllocationItemRepository.saveAll(items);

        return toResponse(allocation, items);
    }

    /** Order lines in the order they were sent; the same line may not appear twice. */
    private Map<UUID, Integer> toQtyMap(List<AllocationLine> lines) {
        Map<UUID, Integer> qtyByOrderItemId = new LinkedHashMap<>();
        for (AllocationLine line : lines) {
            if (qtyByOrderItemId.putIfAbsent(line.orderItemId(), line.allocatedQty()) != null) {
                throw new BadRequestException("Item " + line.orderItemId() + " is in the list more than once");
            }
        }
        return qtyByOrderItemId;
    }

    /** The database allows one allocation per order. */
    private void requireNoExistingAllocation(UUID orderId) {
        if (dispatchAllocationRepository.existsByOrderId(orderId)) {
            throw new ConflictException("This order already has a dispatch allocation");
        }
    }

    private DispatchAllocationItem newItem(DispatchAllocation allocation, UUID orderItemId, Integer allocatedQty) {
        DispatchAllocationItem item = new DispatchAllocationItem();
        item.setDispatchAllocationId(allocation.getDispatchAllocationId());
        item.setOrderItemId(orderItemId);
        item.setAllocatedQty(allocatedQty);
        return item;
    }

    private WarehouseAllocationResponse toResponse(DispatchAllocation allocation, List<DispatchAllocationItem> items) {
        return new WarehouseAllocationResponse(
                allocation.getDispatchAllocationId(),
                allocation.getScheduleId(),
                allocation.getOrderId(),
                allocation.getAgencyId(),
                allocation.getPickupScheduledAt(),
                allocation.getLoadingBay(),
                allocation.getStatus(),
                allocation.getNotes(),
                items.stream()
                        .map(item -> new WarehouseAllocationResponse.Item(
                                item.getAllocationItemId(), item.getOrderItemId(), item.getAllocatedQty()))
                        .toList()
        );
    }
}
