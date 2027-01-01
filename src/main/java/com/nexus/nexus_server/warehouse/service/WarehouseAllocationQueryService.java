package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.shipment.repository.VehiclePassRepository;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.*;
import com.nexus.nexus_server.warehouse.entity.*;
import com.nexus.nexus_server.warehouse.enums.DispatchScheduleStatus;
import com.nexus.nexus_server.warehouse.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WarehouseAllocationQueryService {
    private final DispatchAllocationRepository allocationRepository;
    private final DispatchAllocationItemRepository itemRepository;
    private final DispatchScheduleRepository scheduleRepository;
    private final AgencyOrderItemRepository orderItemRepository;
    private final AgencyRepository agencyRepository;
    private final WarehouseSupervisorRepository supervisorRepository;
    private final WarehouseContextService contextService;
    private final ShipmentTripRepository tripRepository;
    private final VehiclePassRepository vehiclePassRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final AppUserRepository appUserRepository;

    public WarehouseAllocationQueryService(DispatchAllocationRepository allocationRepository,
            DispatchAllocationItemRepository itemRepository, DispatchScheduleRepository scheduleRepository,
            AgencyOrderItemRepository orderItemRepository, AgencyRepository agencyRepository,
            WarehouseSupervisorRepository supervisorRepository, WarehouseContextService contextService,
            ShipmentTripRepository tripRepository, VehiclePassRepository vehiclePassRepository, VehicleRepository vehicleRepository,
            DriverRepository driverRepository, AppUserRepository appUserRepository) {
        this.allocationRepository = allocationRepository; this.itemRepository = itemRepository;
        this.scheduleRepository = scheduleRepository; this.orderItemRepository = orderItemRepository;
        this.agencyRepository = agencyRepository; this.supervisorRepository = supervisorRepository;
        this.contextService = contextService; this.tripRepository = tripRepository; this.vehiclePassRepository = vehiclePassRepository;
        this.vehicleRepository = vehicleRepository; this.driverRepository = driverRepository;
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public List<WarehouseAllocationDetailResponse> list(CustomUserDetails user) {
        UUID warehouseId = contextService.getWarehouseId(user);
        return allocationRepository.findAllForWarehouse(warehouseId).stream().map(this::toResponse).toList();
    }


    @Transactional
    public WarehouseAllocationDetailResponse verifyVehicle(UUID allocationId, WarehouseVehicleVerificationRequest request, CustomUserDetails user) {
        requireAdmin(user); DispatchAllocation allocation = findOwned(allocationId, user);
        ShipmentTrip trip = tripRepository.findByDispatchAllocationIdIn(List.of(allocationId)).stream().findFirst()
                .orElseThrow(() -> new com.nexus.nexus_server.common.exception.ConflictException("Agency has not assigned a vehicle and driver to this shipment yet"));
        Vehicle vehicle = vehicleRepository.findById(trip.getVehicleId()).orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Assigned vehicle not found"));
        var driver = driverRepository.findById(trip.getDriverId()).orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Assigned driver not found"));
        if (!vehicle.getRegistrationNumber().equalsIgnoreCase(request.registration().trim())
                || !driver.getFullName().equalsIgnoreCase(request.driverName().trim())
                ||!Objects.equals(driver.getContactNumber(), request.driverPhone().trim())) {
            throw new com.nexus.nexus_server.common.exception.ConflictException(
            "Entered vehicle or driver details do not match the agency's shipment trip");
      }
        allocation.setVehicleVerifiedAt(OffsetDateTime.now()); allocation.setVehicleVerifiedBy(user.getUserId());
        allocation.setVehicleVerificationChecks(String.join("\n", request.checks()));
        return toResponse(allocation);
    }

    @Transactional(readOnly = true)
    public List<Map<String, String>> supervisors(CustomUserDetails user) {
        UUID warehouseId = contextService.getWarehouseId(user);
        return supervisorRepository.findAll().stream().filter(s -> warehouseId.equals(s.getWarehouseId()))
                .map(s -> appUserRepository.findById(s.getUserId()).map(u -> Map.of("userId", u.getUserId().toString(), "fullName", u.getFullName())).orElse(null))
                .filter(Objects::nonNull).toList();
    }

    @Transactional
    public WarehouseAllocationDetailResponse schedule(UUID allocationId, WarehouseScheduleUpdateRequest request, CustomUserDetails user) {
        requireAdmin(user);
        DispatchAllocation allocation = findOwned(allocationId, user);
        requireOpen(allocation);
        DispatchSchedule schedule = scheduleRepository.findById(allocation.getScheduleId())
                .orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Dispatch schedule not found"));
        WarehouseSupervisor supervisor = supervisorRepository.findById(request.supervisorId())
                .orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Warehouse supervisor not found"));
        if (!supervisor.getWarehouseId().equals(schedule.getWarehouseId())) throw new AccessDeniedException("Supervisor belongs to another warehouse");
        if (request.pickupScheduledAt() != null && AppTime.toBusinessDate(request.pickupScheduledAt()).isBefore(AppTime.today()))
            throw new com.nexus.nexus_server.common.exception.BadRequestException("Pickup date cannot be in the past");
        // A schedule can hold several orders: give this order its own one before changing it.
        boolean changed = !request.supervisorId().equals(schedule.getSupervisorId())
                || !request.pickupScheduledAt().toLocalDate().equals(schedule.getScheduledDate());
        if (changed && allocationRepository.existsByScheduleIdAndDispatchAllocationIdNot(schedule.getScheduleId(), allocationId)) {
            DispatchSchedule own = new DispatchSchedule();
            own.setHandoverId(schedule.getHandoverId());
            own.setWarehouseId(schedule.getWarehouseId());
            own.setCreatedBy(schedule.getCreatedBy());
            own.setSupervisorId(request.supervisorId());
            own.setScheduledDate(request.pickupScheduledAt().toLocalDate());
            own.setStatus(DispatchScheduleStatus.PUBLISHED);
            schedule = scheduleRepository.save(own);
            allocation.setScheduleId(schedule.getScheduleId());
        }
        schedule.setSupervisorId(request.supervisorId());
        schedule.setScheduledDate(request.pickupScheduledAt().toLocalDate());
        schedule.setStatus(DispatchScheduleStatus.PUBLISHED);
        allocation.setPickupScheduledAt(request.pickupScheduledAt());
        allocation.setLoadingBay(request.loadingBay().trim());
        allocation.setDeliveryFee(request.deliveryFee());
        // Keep an already-created agency trip and its pass valid date aligned with a reschedule.
        tripRepository.findByDispatchAllocationIdIn(List.of(allocationId)).stream().findFirst().ifPresent(trip -> {
            trip.setExpectedPickupAt(request.pickupScheduledAt());
            vehiclePassRepository.findByShipmentTripId(trip.getShipmentTripId()).ifPresent(pass -> pass.setValidOn(AppTime.toBusinessDate(request.pickupScheduledAt())));
        });
        if (request.reason() != null && !request.reason().isBlank()) allocation.setNotes(request.reason().trim());
        return toResponse(allocation);
    }

    @Transactional
    public WarehouseAllocationDetailResponse preparation(UUID allocationId, WarehousePreparationRequest request, CustomUserDetails user) {
        DispatchAllocation allocation = findOwned(allocationId, user);
        requireAssignedSupervisor(allocation, user);
        requireOpen(allocation);
        allocation.setVehicleArrived(request.vehicleArrived());
        allocation.setParkingArea(request.parkingArea().trim());
        boolean supervisor = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_SUPERVISOR"));
        if (supervisor) allocation.setSupervisorPickupChecks(String.join("\n", request.checks()));
        else allocation.setPreparationChecks(String.join("\n", request.checks()));
        return toResponse(allocation);
    }

    @Transactional
    public WarehouseAllocationDetailResponse loaded(UUID allocationId, WarehouseLoadedQuantitiesRequest request, CustomUserDetails user) {
        DispatchAllocation allocation = findOwned(allocationId, user);
        requireAssignedSupervisor(allocation, user);
        requireOpen(allocation);
        List<DispatchAllocationItem> items = itemRepository.findByDispatchAllocationId(allocationId);
        Set<UUID> ids = items.stream().map(DispatchAllocationItem::getAllocationItemId).collect(Collectors.toSet());
        for (Map.Entry<UUID,Integer> entry : request.quantities().entrySet()) {
            if (!ids.contains(entry.getKey())) throw new com.nexus.nexus_server.common.exception.BadRequestException("An item does not belong to this allocation");
            if (entry.getValue() == null || entry.getValue() < 0) throw new com.nexus.nexus_server.common.exception.BadRequestException("Loaded quantities cannot be negative");
            DispatchAllocationItem item = items.stream().filter(i -> i.getAllocationItemId().equals(entry.getKey())).findFirst().orElseThrow();
            if (entry.getValue() > item.getAllocatedQty()) throw new com.nexus.nexus_server.common.exception.BadRequestException("Loaded quantity exceeds allocated quantity");
            item.setLoadedQty(entry.getValue());
        }
        return toResponse(allocation);
    }

    @Transactional
    public WarehouseAllocationDetailResponse markForReview(UUID id, CustomUserDetails user) {
        requireAdmin(user); DispatchAllocation a = findOwned(id,user); a.setReviewStatus("TO_REVIEW"); return toResponse(a);
    }
    @Transactional
    public WarehouseAllocationDetailResponse correction(UUID id, String reason, CustomUserDetails user) {
        requireAdmin(user);  if (reason == null || reason.isBlank()) throw new com.nexus.nexus_server.common.exception.BadRequestException("Correction reason is required");
        DispatchAllocation a = findOwned(id,user); a.setReviewStatus("RETURNED"); a.setCorrectionReason(reason.trim()); return toResponse(a);
    }
    @Transactional
    public WarehouseAllocationDetailResponse approve(UUID id, CustomUserDetails user) {
        requireAdmin(user); DispatchAllocation a = findOwned(id,user); a.setReviewStatus("APPROVED"); a.setCorrectionReason(null); return toResponse(a);
    }
    @Transactional
    public WarehouseAllocationDetailResponse dispatchReview(UUID id, WarehouseReviewRequest request, CustomUserDetails user) {
        requireAdmin(user); DispatchAllocation a = findOwned(id,user);
        if (!request.approved() && (request.reason() == null || request.reason().isBlank())) throw new com.nexus.nexus_server.common.exception.BadRequestException("A return reason is required");
        a.setDispatchReviewStatus(request.approved() ? "APPROVED" : "RETURNED");
        a.setDispatchReviewReason(request.approved() ? null : request.reason().trim());
        a.setDispatchReviewChecks(request.checks() == null ? null : String.join("\n", request.checks()));
        return toResponse(a);
    }
    @Transactional
    public WarehouseAllocationDetailResponse supervisorReview(UUID id, WarehouseSupervisorReviewRequest request, CustomUserDetails user) {
        DispatchAllocation a = findOwned(id,user);
        requireAssignedSupervisor(a, user);
        a.setSupervisorReviewedAt(OffsetDateTime.now());
        a.setSupervisorReviewChecks(String.join("\n", request.checks()));
        return toResponse(a);
    }


    private void requireOpen(DispatchAllocation allocation) {
        String status = String.valueOf(allocation.getStatus());
        if (Set.of("PICKED_UP", "DELIVERED", "REJECTED", "CANCELLED").contains(status))
            throw new com.nexus.nexus_server.common.exception.ConflictException("Allocation is " + status + " and can no longer be changed");
    }

    private void requireAssignedSupervisor(DispatchAllocation allocation, CustomUserDetails user) {
        boolean supervisor = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_SUPERVISOR"));
        if (!supervisor) return;
        DispatchSchedule schedule = scheduleRepository.findById(allocation.getScheduleId()).orElseThrow();
        if (!user.getUserId().equals(schedule.getSupervisorId())) throw new AccessDeniedException("Dispatch is not assigned to this supervisor");
    }

    private DispatchAllocation findOwned(UUID id, CustomUserDetails user) {
        DispatchAllocation a = allocationRepository.findById(id).orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Dispatch allocation not found"));
        DispatchSchedule s = scheduleRepository.findById(a.getScheduleId()).orElseThrow(() -> new com.nexus.nexus_server.common.exception.ResourceNotFoundException("Dispatch schedule not found"));
        if (!s.getWarehouseId().equals(contextService.getWarehouseId(user))) throw new AccessDeniedException("Allocation belongs to another warehouse");
        return a;
    }
    private void requireAdmin(CustomUserDetails user) {
        if (user.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_ADMIN"))) throw new AccessDeniedException("Only a warehouse admin can perform this action");
    }
    private WarehouseAllocationDetailResponse toResponse(DispatchAllocation a) {
        DispatchSchedule schedule = scheduleRepository.findById(a.getScheduleId()).orElse(null);
        Agency agency = agencyRepository.findById(a.getAgencyId()).orElse(null);
        List<DispatchAllocationItem> items = itemRepository.findByDispatchAllocationId(a.getDispatchAllocationId());
        Map<UUID, AgencyOrderItem> orderItems = orderItemRepository.findAllById(items.stream().map(DispatchAllocationItem::getOrderItemId).toList()).stream().collect(Collectors.toMap(AgencyOrderItem::getOrderItemId, x -> x));
        List<WarehouseAllocationDetailResponse.Item> itemDtos = items.stream().map(i -> {
            AgencyOrderItem oi = orderItems.get(i.getOrderItemId());
            return new WarehouseAllocationDetailResponse.Item(i.getAllocationItemId(), i.getOrderItemId(), oi == null ? "Product" : oi.getProduct().getProductName(), i.getAllocatedQty(), i.getLoadedQty());
        }).toList();
        List<String> checks = a.getPreparationChecks() == null || a.getPreparationChecks().isBlank()
        ? List.of() : Arrays.asList(a.getPreparationChecks().split("\\n"));

        List<String> supervisorChecks = a.getSupervisorPickupChecks() == null || a.getSupervisorPickupChecks().isBlank()
        ? List.of() : Arrays.asList(a.getSupervisorPickupChecks().split("\\n"));

        List<String> vehicleChecks = a.getVehicleVerificationChecks() == null || a.getVehicleVerificationChecks().isBlank()
        ? List.of() : Arrays.asList(a.getVehicleVerificationChecks().split("\\n"));

        List<String> dispatchChecks = a.getDispatchReviewChecks() == null || a.getDispatchReviewChecks().isBlank()
        ? List.of() : Arrays.asList(a.getDispatchReviewChecks().split("\\n"));

        List<String> supervisorReviewChecks = a.getSupervisorReviewChecks() == null || a.getSupervisorReviewChecks().isBlank()
        ? List.of() : Arrays.asList(a.getSupervisorReviewChecks().split("\\n"));
        return new WarehouseAllocationDetailResponse(a.getDispatchAllocationId(), a.getOrderId(), a.getAgencyId(), agency == null ? "Agency" : agency.getAgencyName(), a.getPickupScheduledAt(), a.getLoadingBay(), a.getStatus(), a.getDeliveryFee(), schedule == null ? null : schedule.getSupervisorId(), a.getReviewStatus(), a.getCorrectionReason(), a.getVehicleArrived(), a.getParkingArea(), checks, supervisorChecks, a.getDispatchReviewStatus(), a.getDispatchReviewReason(), a.getSupervisorReviewedAt(), a.getVehicleVerifiedAt(), vehicleChecks, dispatchChecks, supervisorReviewChecks, a.getNotes(), a.getCreatedAt(), a.getUpdatedAt(), itemDtos);
    }
}
