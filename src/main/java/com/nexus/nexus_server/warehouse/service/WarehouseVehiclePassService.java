package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.shipment.repository.VehiclePassRepository;
import com.nexus.nexus_server.warehouse.dto.WarehouseVehiclePassResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WarehouseVehiclePassService {
    private final VehiclePassRepository passRepository; private final ShipmentTripRepository tripRepository;
    private final DispatchAllocationRepository allocationRepository; private final DispatchScheduleRepository scheduleRepository;
    private final VehicleRepository vehicleRepository; private final DriverRepository driverRepository;
    private final AgencyRepository agencyRepository; private final WarehouseContextService contextService;
    public WarehouseVehiclePassService(VehiclePassRepository passRepository, ShipmentTripRepository tripRepository,
            DispatchAllocationRepository allocationRepository, DispatchScheduleRepository scheduleRepository,
            VehicleRepository vehicleRepository, DriverRepository driverRepository, AgencyRepository agencyRepository,
            WarehouseContextService contextService) {
        this.passRepository=passRepository; this.tripRepository=tripRepository; this.allocationRepository=allocationRepository;
        this.scheduleRepository=scheduleRepository; this.vehicleRepository=vehicleRepository; this.driverRepository=driverRepository;
        this.agencyRepository=agencyRepository; this.contextService=contextService;
    }
    @Transactional(readOnly=true)
    public List<WarehouseVehiclePassResponse> list(CustomUserDetails user) {
        UUID warehouseId=contextService.getWarehouseId(user);
        List<ShipmentTrip> trips=tripRepository.findAllOfWarehouse(warehouseId);
        if(trips.isEmpty()) return List.of();
        return passRepository.findByShipmentTripIdIn(trips.stream().map(ShipmentTrip::getShipmentTripId).toList())
                .stream().map(pass -> isAdmin(user) ? withQr(pass) : toResponse(pass)).toList();
    }
    @Transactional
    public WarehouseVehiclePassResponse issue(UUID passId, CustomUserDetails user) {
        requireAdmin(user); VehiclePass pass=findOwned(passId,user);
        if(pass.getStatus()!=VehiclePassStatus.REQUESTED) throw new ConflictException("Only a requested pass can be issued");
        ShipmentTrip trip = tripRepository.findById(pass.getShipmentTripId()).orElseThrow(() -> new ResourceNotFoundException("Shipment trip not found"));
        DispatchAllocation allocation = allocationRepository.findById(trip.getDispatchAllocationId()).orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));
        if (allocation.getVehicleVerifiedAt() == null) throw new ConflictException("Verify the vehicle and driver before issuing a pass");
        pass.setStatus(VehiclePassStatus.ISSUED); pass.setIssuedBy(user.getUserId()); pass.setIssuedAt(OffsetDateTime.now());
        if(pass.getQrToken()==null) pass.setQrToken(UUID.randomUUID().toString());
        return withQr(pass);
    }
    @Transactional
    public WarehouseVehiclePassResponse reject(UUID passId, String reason, CustomUserDetails user) {
        requireAdmin(user); if(reason==null || reason.isBlank()) throw new com.nexus.nexus_server.common.exception.BadRequestException("A rejection reason is required");
        VehiclePass pass=findOwned(passId,user);
        if(pass.getStatus()!=VehiclePassStatus.REQUESTED) throw new ConflictException("Only a requested pass can be rejected");
        pass.setStatus(VehiclePassStatus.REJECTED); pass.setRejectionReason(reason.trim()); return toResponse(pass);
    }
    @Transactional(readOnly=true)
    public WarehouseVehiclePassResponse byTrip(UUID shipmentTripId) {
        return passRepository.findByShipmentTripId(shipmentTripId).map(this::toResponse)
                .orElseThrow(()->new ResourceNotFoundException("Vehicle pass not found"));
    }
    private boolean isAdmin(CustomUserDetails user) {
        return user.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_WAREHOUSE_ADMIN"));
    }
    private WarehouseVehiclePassResponse withQr(VehiclePass pass) {
        WarehouseVehiclePassResponse response = toResponse(pass);
        if (pass.getStatus()!=VehiclePassStatus.ISSUED || pass.getQrToken()==null) return response;
        return response.withQrImage(com.nexus.nexus_server.shipment.service.VehiclePassService.qrDataUri("VPASS:" + pass.getQrToken()));
    }
    private VehiclePass findOwned(UUID passId, CustomUserDetails user) {
        VehiclePass pass=passRepository.findById(passId).orElseThrow(()->new ResourceNotFoundException("Vehicle pass not found"));
        ShipmentTrip trip=tripRepository.findById(pass.getShipmentTripId()).orElseThrow(()->new ResourceNotFoundException("Shipment trip not found"));
        DispatchAllocation allocation=allocationRepository.findById(trip.getDispatchAllocationId()).orElseThrow(()->new ResourceNotFoundException("Dispatch allocation not found"));
        UUID warehouseId=scheduleRepository.findById(allocation.getScheduleId()).orElseThrow(()->new ResourceNotFoundException("Dispatch schedule not found")).getWarehouseId();
        if(!warehouseId.equals(contextService.getWarehouseId(user))) throw new AccessDeniedException("Vehicle pass belongs to another warehouse");
        return pass;
    }
    private void requireAdmin(CustomUserDetails user) {
        if(user.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_WAREHOUSE_ADMIN"))) throw new AccessDeniedException("Only a warehouse admin can issue or reject passes");
    }
    private WarehouseVehiclePassResponse toResponse(VehiclePass pass) {
        ShipmentTrip trip=tripRepository.findById(pass.getShipmentTripId()).orElseThrow();
        DispatchAllocation allocation=allocationRepository.findById(trip.getDispatchAllocationId()).orElseThrow();
        Vehicle vehicle=vehicleRepository.findById(trip.getVehicleId()).orElse(null);
        Driver driver=driverRepository.findById(trip.getDriverId()).orElse(null);
        var agency=agencyRepository.findById(allocation.getAgencyId()).orElse(null);
        return new WarehouseVehiclePassResponse(pass.getPassId(),pass.getPassNumber(),pass.getShipmentTripId(),
                allocation.getDispatchAllocationId(),allocation.getAgencyId(),agency==null?"Agency":agency.getAgencyName(),
                trip.getVehicleId(),vehicle==null?"Unknown":vehicle.getRegistrationNumber(),trip.getDriverId(),
                driver==null?"Unknown":driver.getFullName(),driver==null?null:driver.getContactNumber(),trip.getAgentId(),
                pass.getValidOn(),pass.getStatus(),pass.getIssuedBy(),pass.getIssuedAt(),pass.getVerifiedBy(),pass.getVerifiedAt(),
                null,pass.getRejectionReason(),null);
    }
}
