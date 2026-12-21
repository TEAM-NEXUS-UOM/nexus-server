package com.nexus.nexus_server.shipment.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CreateShipmentTripRequest;
import com.nexus.nexus_server.shipment.dto.ShipmentTripResponse;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.mapper.ShipmentTripMapper;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/** Business rules for agency lorry trips between the warehouse and the agency. */
@Service
public class ShipmentTripService {

    /** Allocations that can still get a lorry: not yet picked up, rejected or cancelled. */
    private static final Set<DispatchAllocationStatus> SENDABLE_ALLOCATION_STATUSES = EnumSet.of(
            DispatchAllocationStatus.PENDING,
            DispatchAllocationStatus.ACCEPTED,
            DispatchAllocationStatus.READY_FOR_PICKUP
    );

    private final ShipmentTripRepository shipmentTripRepository;
    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final AgencyManagerRepository agencyManagerRepository;

    public ShipmentTripService(
            ShipmentTripRepository shipmentTripRepository,
            DispatchAllocationRepository dispatchAllocationRepository,
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            AgencyManagerRepository agencyManagerRepository
    ) {
        this.shipmentTripRepository = shipmentTripRepository;
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.agencyManagerRepository = agencyManagerRepository;
    }

    /**
     * Schedules an agency lorry to collect an allocation from the warehouse.
     * The vehicle is marked ON_TRIP so it cannot be booked twice.
     */
    @Transactional
    public ShipmentTripResponse createShipmentTrip(CreateShipmentTripRequest request, CustomUserDetails user) {
        UUID agencyId = findManagerAgencyId(user);

        DispatchAllocation allocation = findSendableAllocation(request.dispatchAllocationId(), agencyId);
        Vehicle vehicle = findAvailableVehicle(request.vehicleId(), agencyId);
        Driver driver = findActiveDriver(request.driverId(), agencyId);

        ShipmentTrip trip = new ShipmentTrip();
        trip.setDispatchAllocationId(allocation.getDispatchAllocationId());
        trip.setVehicleId(vehicle.getVehicleId());
        trip.setDriverId(driver.getDriverId());
        trip.setScheduledBy(user.getUserId());
        trip.setExpectedPickupAt(request.expectedPickupAt());
        trip.setStatus(ShipmentTripStatus.SCHEDULED);

        // Saved automatically when the transaction ends (Hibernate dirty checking)
        vehicle.setOperationalStatus(VehicleStatus.ON_TRIP);

        return ShipmentTripMapper.toResponse(shipmentTripRepository.save(trip));
    }

    /**
     * Marks the lorry as on its way to the agency.
     * Called by the warehouse pickup endpoint once the goods are loaded.
     */
    @Transactional
    public void markPickedUp(UUID shipmentTripId) {
        ShipmentTrip trip = shipmentTripRepository.findById(shipmentTripId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment trip not found"));

        if (trip.getStatus() != ShipmentTripStatus.SCHEDULED) {
            throw new ConflictException("Shipment trip is " + trip.getStatus() + " and cannot be picked up");
        }

        trip.setStatus(ShipmentTripStatus.IN_TRANSIT);
        trip.setPickedUpAt(AppTime.now());
    }

    // ---------- helpers: each one loads a record and checks one rule set ----------

    private UUID findManagerAgencyId(CustomUserDetails user) {
        return agencyManagerRepository.findById(user.getUserId())
                .map(AgencyManager::getAgencyId)
                .orElseThrow(() -> new AccessDeniedException("Agency manager profile not found"));
    }

    private DispatchAllocation findSendableAllocation(UUID allocationId, UUID agencyId) {
        DispatchAllocation allocation = dispatchAllocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));
        requireSameAgency(allocation.getAgencyId(), agencyId, "Dispatch allocation");

        if (!SENDABLE_ALLOCATION_STATUSES.contains(allocation.getStatus())) {
            throw new ConflictException("Allocation is " + allocation.getStatus() + " and cannot be collected");
        }
        if (shipmentTripRepository.existsByDispatchAllocationId(allocationId)) {
            throw new ConflictException("A lorry is already scheduled for this allocation");
        }
        return allocation;
    }

    private Vehicle findAvailableVehicle(UUID vehicleId, UUID agencyId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        requireSameAgency(vehicle.getAgencyId(), agencyId, "Vehicle");

        if (!vehicle.isActive() || vehicle.getOperationalStatus() != VehicleStatus.AVAILABLE) {
            throw new ConflictException("Vehicle is not available");
        }
        return vehicle;
    }

    private Driver findActiveDriver(UUID driverId, UUID agencyId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found"));
        requireSameAgency(driver.getAgencyId(), agencyId, "Driver");

        if (!driver.isActive()) {
            throw new ConflictException("Driver is not active");
        }
        return driver;
    }

    private void requireSameAgency(UUID ownerAgencyId, UUID myAgencyId, String recordName) {
        if (!myAgencyId.equals(ownerAgencyId)) {
            throw new AccessDeniedException(recordName + " belongs to another agency");
        }
    }
}