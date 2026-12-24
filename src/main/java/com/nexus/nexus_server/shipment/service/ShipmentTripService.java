package com.nexus.nexus_server.shipment.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CreateShipmentTripRequest;
import com.nexus.nexus_server.shipment.dto.MarkShipmentArrivedRequest;
import com.nexus.nexus_server.shipment.dto.ReceivedItemRequest;
import com.nexus.nexus_server.shipment.dto.ShipmentArrivalResponse;
import com.nexus.nexus_server.shipment.dto.StockAddedResponse;
import com.nexus.nexus_server.shipment.dto.ShipmentTripResponse;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.mapper.ShipmentTripMapper;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.dto.ReceivedStockLine;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.service.AgencyStockService;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final AgentRepository agentRepository;
    private final AgencyManagerRepository agencyManagerRepository;
    private final DispatchAllocationService dispatchAllocationService;
    private final AgencyStockService agencyStockService;
    private final VehiclePassService vehiclePassService;

    public ShipmentTripService(
            ShipmentTripRepository shipmentTripRepository,
            DispatchAllocationRepository dispatchAllocationRepository,
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            AgentRepository agentRepository,
            AgencyManagerRepository agencyManagerRepository,
            DispatchAllocationService dispatchAllocationService,
            AgencyStockService agencyStockService,
            VehiclePassService vehiclePassService
    ) {
        this.shipmentTripRepository = shipmentTripRepository;
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.agentRepository = agentRepository;
        this.agencyManagerRepository = agencyManagerRepository;
        this.dispatchAllocationService = dispatchAllocationService;
        this.agencyStockService = agencyStockService;
        this.vehiclePassService = vehiclePassService;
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
        Agent agent = findActiveAgent(request.agentId(), agencyId);

        ShipmentTrip trip = new ShipmentTrip();
        trip.setDispatchAllocationId(allocation.getDispatchAllocationId());
        trip.setVehicleId(vehicle.getVehicleId());
        trip.setDriverId(driver.getDriverId());
        trip.setAgentId(agent.getUserId());
        trip.setScheduledBy(user.getUserId());
        trip.setExpectedPickupAt(request.expectedPickupAt());
        trip.setStatus(ShipmentTripStatus.SCHEDULED);

        // Saved automatically when the transaction ends (Hibernate dirty checking)
        vehicle.setOperationalStatus(VehicleStatus.ON_TRIP);

        ShipmentTrip savedTrip = shipmentTripRepository.save(trip);

        // The warehouse issues this pass later; same transaction, so trip and pass are saved together

        vehiclePassService.requestPass(savedTrip, allocation);

        return ShipmentTripMapper.toResponse(savedTrip);
    }

    /** All lorry trips of the manager's agency, newest first. */
    @Transactional(readOnly = true)
    public List<ShipmentTripResponse> listShipmentTrips(CustomUserDetails user) {
        UUID agencyId = findManagerAgencyId(user);
        return shipmentTripRepository.findAllOfAgency(agencyId).stream()
                .map(ShipmentTripMapper::toResponse)
                .toList();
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

    /**
     * Marks the lorry as arrived at the agency. In one transaction it records what was received,
     * closes the allocation, adds the goods to agency stock and frees the vehicle.
     *
     * @param request optional; only items that arrived short need to be listed
     */
    @Transactional
    public ShipmentArrivalResponse markArrived(
            UUID shipmentTripId,
            MarkShipmentArrivedRequest request,
            CustomUserDetails user
    ) {
        UUID agencyId = findManagerAgencyId(user);

        ShipmentTrip trip = shipmentTripRepository.findById(shipmentTripId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment trip not found"));
        requireTripOfAgency(trip, agencyId);

        if (trip.getStatus() != ShipmentTripStatus.IN_TRANSIT) {
            throw new ConflictException("Shipment trip is " + trip.getStatus() + " and cannot arrive");
        }

        // Hasuni's module: record received quantities and close the allocation
        List<ReceivedStockLine> receivedLines = dispatchAllocationService.markDelivered(
                trip.getDispatchAllocationId(), agencyId, toReceivedQtyMap(request)
        );

        // Hasuni's module: add each received product to the agency's stock (0 received adds nothing)
        List<StockAddedResponse> stockAdded = receivedLines.stream()
                .filter(line -> line.quantity() > 0)
                .map(line -> new StockAddedResponse(
                        line.productId(),
                        line.quantity(),
                        agencyStockService.addStock(
                                agencyId,
                                line.productId(),
                                line.quantity(),
                                AgencyStockService.REFERENCE_DISPATCH_ALLOCATION,
                                trip.getDispatchAllocationId(),
                                user.getUserId()
                        )
                ))
                .toList();

        // The lorry is back, so it can be booked again
        vehicleRepository.findById(trip.getVehicleId())
                .ifPresent(vehicle -> vehicle.setOperationalStatus(VehicleStatus.AVAILABLE));

        trip.setStatus(ShipmentTripStatus.ARRIVED);
        trip.setArrivedAt(AppTime.now());

        return new ShipmentArrivalResponse(ShipmentTripMapper.toResponse(trip), stockAdded);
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

    private Agent findActiveAgent(UUID agentId, UUID agencyId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found"));
        requireSameAgency(agent.getAgencyId(), agencyId, "Agent");

        if (agent.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ConflictException("Agent is not active");
        }
        return agent;
    }

    /** The trip's allocation must belong to the manager's agency. */
    private void requireTripOfAgency(ShipmentTrip trip, UUID agencyId) {
        DispatchAllocation allocation = dispatchAllocationRepository.findById(trip.getDispatchAllocationId())
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch allocation not found"));
        requireSameAgency(allocation.getAgencyId(), agencyId, "Shipment trip");
    }

    /** Turns the optional request list into allocationItemId → receivedQty. */
    private Map<UUID, Integer> toReceivedQtyMap(MarkShipmentArrivedRequest request) {
        Map<UUID, Integer> receivedQtyByItemId = new HashMap<>();
        if (request == null || request.items() == null) {
            return receivedQtyByItemId;
        }
        for (ReceivedItemRequest item : request.items()) {
            if (receivedQtyByItemId.put(item.allocationItemId(), item.receivedQty()) != null) {
                throw new BadRequestException("Item " + item.allocationItemId() + " is listed more than once");
            }
        }
        return receivedQtyByItemId;
    }

    private void requireSameAgency(UUID ownerAgencyId, UUID myAgencyId, String recordName) {
        if (!myAgencyId.equals(ownerAgencyId)) {
            throw new AccessDeniedException(recordName + " belongs to another agency");
        }
    }
}