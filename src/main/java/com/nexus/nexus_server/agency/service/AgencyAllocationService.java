package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.AgencyAllocationResponse;
import com.nexus.nexus_server.agency.dto.AllocationItemResponse;
import com.nexus.nexus_server.agency.dto.AllocationReviewResponse;
import com.nexus.nexus_server.agency.dto.ReviewAllocationRequest;
import com.nexus.nexus_server.agency.entity.DispatchReview;
import com.nexus.nexus_server.agency.enums.ReviewOutcome;
import com.nexus.nexus_server.agency.repository.DispatchReviewRepository;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The agency's view of goods the warehouse set aside for it, and the agency's accept / reject. */
@Service
public class AgencyAllocationService {

    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final DispatchAllocationItemRepository dispatchAllocationItemRepository;
    private final DispatchScheduleRepository dispatchScheduleRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final ShipmentTripRepository shipmentTripRepository;
    private final DispatchReviewRepository dispatchReviewRepository;
    private final DispatchAllocationService dispatchAllocationService;
    private final AgencyContextService agencyContextService;

    public AgencyAllocationService(
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository,
            DispatchScheduleRepository dispatchScheduleRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            ShipmentTripRepository shipmentTripRepository,
            DispatchReviewRepository dispatchReviewRepository,
            DispatchAllocationService dispatchAllocationService,
            AgencyContextService agencyContextService
    ) {
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
        this.dispatchScheduleRepository = dispatchScheduleRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.shipmentTripRepository = shipmentTripRepository;
        this.dispatchReviewRepository = dispatchReviewRepository;
        this.dispatchAllocationService = dispatchAllocationService;
        this.agencyContextService = agencyContextService;
    }

    /** The agency's allocations (optionally one status, e.g. PENDING = waiting for a decision). */
    @Transactional(readOnly = true)
    public List<AgencyAllocationResponse> listAllocations(DispatchAllocationStatus status, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        List<DispatchAllocation> allocations = (status == null)
                ? dispatchAllocationRepository.findByAgencyIdOrderByPickupScheduledAtDesc(agencyId)
                : dispatchAllocationRepository.findByAgencyIdAndStatusOrderByPickupScheduledAtDesc(agencyId, status);
        if (allocations.isEmpty()) {
            return List.of();
        }
        List<UUID> allocationIds = allocations.stream().map(DispatchAllocation::getDispatchAllocationId).toList();

        // Load the related rows once per table, not once per allocation
        Map<UUID, DispatchSchedule> scheduleById = dispatchScheduleRepository
                .findAllById(allocations.stream().map(DispatchAllocation::getScheduleId).distinct().toList())
                .stream().collect(Collectors.toMap(DispatchSchedule::getScheduleId, Function.identity()));
        Map<UUID, UUID> tripIdByAllocation = shipmentTripRepository.findByDispatchAllocationIdIn(allocationIds)
                .stream().collect(Collectors.toMap(ShipmentTrip::getDispatchAllocationId, ShipmentTrip::getShipmentTripId));
        Map<UUID, List<AllocationItemResponse>> itemsByAllocation = loadItems(allocationIds);

        return allocations.stream()
                .map(allocation -> {
                    DispatchSchedule schedule = scheduleById.get(allocation.getScheduleId());
                    return new AgencyAllocationResponse(
                            allocation.getDispatchAllocationId(),
                            allocation.getOrderId(),
                            schedule == null ? null : schedule.getWarehouseId(),
                            schedule == null ? null : schedule.getScheduledDate(),
                            allocation.getPickupScheduledAt(),
                            allocation.getLoadingBay(),
                            allocation.getStatus(),
                            allocation.getNotes(),
                            tripIdByAllocation.get(allocation.getDispatchAllocationId()),
                            itemsByAllocation.getOrDefault(allocation.getDispatchAllocationId(), List.of())
                    );
                })
                .toList();
    }

    /**
     * Saves the manager's review. ACCEPTED or REJECTED changes the allocation status;
     * CHANGE_REQUESTED leaves it PENDING for the warehouse to adjust. Comments are required
     * unless the outcome is ACCEPTED.
     */
    @Transactional
    public AllocationReviewResponse reviewAllocation(
            UUID allocationId,
            ReviewAllocationRequest request,
            CustomUserDetails user
    ) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        DispatchAllocation allocation = dispatchAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));
        agencyContextService.requireSameAgency(allocation.getAgencyId(), agencyId, "Dispatch allocation");

        boolean hasComments = request.comments() != null && !request.comments().isBlank();
        if (request.outcome() != ReviewOutcome.ACCEPTED && !hasComments) {
            throw new BadRequestException("comments are required when the outcome is " + request.outcome());
        }

        // Warehouse module changes its own table (checks the allocation is still PENDING)
        if (request.outcome() == ReviewOutcome.ACCEPTED) {
            dispatchAllocationService.applyAgencyReview(allocationId, DispatchAllocationStatus.ACCEPTED);
        } else if (request.outcome() == ReviewOutcome.REJECTED) {
            dispatchAllocationService.applyAgencyReview(allocationId, DispatchAllocationStatus.REJECTED);
        }

        DispatchReview review = new DispatchReview();
        review.setDispatchAllocationId(allocationId);
        review.setReviewedBy(user.getUserId());
        review.setOutcome(request.outcome());
        review.setComments(hasComments ? request.comments().trim() : null);
        review.setReviewedAt(AppTime.now());
        dispatchReviewRepository.save(review);

        return new AllocationReviewResponse(
                review.getReviewId(),
                allocationId,
                review.getOutcome(),
                review.getComments(),
                review.getReviewedAt(),
                allocation.getStatus()
        );
    }

    private Map<UUID, List<AllocationItemResponse>> loadItems(List<UUID> allocationIds) {
        List<DispatchAllocationItem> items = dispatchAllocationItemRepository.findByDispatchAllocationIdIn(allocationIds);
        Map<UUID, AgencyOrderItem> orderItemById = agencyOrderItemRepository
                .findAllById(items.stream().map(DispatchAllocationItem::getOrderItemId).toList())
                .stream().collect(Collectors.toMap(AgencyOrderItem::getOrderItemId, Function.identity()));

        return items.stream().collect(Collectors.groupingBy(
                DispatchAllocationItem::getDispatchAllocationId,
                Collectors.mapping(item -> {
                    AgencyOrderItem orderItem = orderItemById.get(item.getOrderItemId());
                    return new AllocationItemResponse(
                            item.getAllocationItemId(),
                            orderItem == null ? null : orderItem.getProduct().getProductId(),
                            orderItem == null ? null : orderItem.getProduct().getProductName(),
                            item.getAllocatedQty(),
                            item.getLoadedQty(),
                            item.getReceivedQty()
                    );
                }, Collectors.toList())
        ));
    }
}
