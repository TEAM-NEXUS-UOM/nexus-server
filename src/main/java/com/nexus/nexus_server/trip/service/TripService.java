package com.nexus.nexus_server.trip.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.entity.OperationalArea;
import com.nexus.nexus_server.agent.entity.RetailOutlet;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.agent.repository.OperationalAreaRepository;
import com.nexus.nexus_server.agent.repository.RetailOutletRepository;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.CreateTripRequest;
import com.nexus.nexus_server.trip.dto.CreateTripStopRequest;
import com.nexus.nexus_server.trip.dto.TripItemRequest;
import com.nexus.nexus_server.trip.dto.TripItemResponse;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.entity.OutletAllocation;
import com.nexus.nexus_server.trip.entity.OutletAllocationItem;
import com.nexus.nexus_server.trip.entity.TripStop;
import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import com.nexus.nexus_server.trip.enums.OutletAllocationStatus;
import com.nexus.nexus_server.trip.enums.TripStopStatus;
import com.nexus.nexus_server.trip.mapper.TripMapper;
import com.nexus.nexus_server.trip.repository.DeliveryTripRepository;
import com.nexus.nexus_server.trip.repository.OutletAllocationItemRepository;
import com.nexus.nexus_server.trip.repository.OutletAllocationRepository;
import com.nexus.nexus_server.trip.repository.TripStopRepository;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Delivery trips: an agent, a vehicle and the shops they deliver to on one day. */
@Service
public class TripService {

    /** Vehicle statuses that cannot be planned onto a trip. */
    private static final Set<VehicleStatus> UNUSABLE_VEHICLE_STATUSES = EnumSet.of(
            VehicleStatus.UNDER_MAINTENANCE,
            VehicleStatus.OUT_OF_SERVICE
    );

    private final DeliveryTripRepository deliveryTripRepository;
    private final TripStopRepository tripStopRepository;
    private final OutletAllocationRepository outletAllocationRepository;
    private final OutletAllocationItemRepository outletAllocationItemRepository;
    private final AgencyManagerRepository agencyManagerRepository;
    private final AgentRepository agentRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final RetailOutletRepository retailOutletRepository;
    private final OperationalAreaRepository operationalAreaRepository;
    private final AgencyInventoryRepository agencyInventoryRepository;

    public TripService(
            DeliveryTripRepository deliveryTripRepository,
            TripStopRepository tripStopRepository,
            OutletAllocationRepository outletAllocationRepository,
            OutletAllocationItemRepository outletAllocationItemRepository,
            AgencyManagerRepository agencyManagerRepository,
            AgentRepository agentRepository,
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            RetailOutletRepository retailOutletRepository,
            OperationalAreaRepository operationalAreaRepository,
            AgencyInventoryRepository agencyInventoryRepository
    ) {
        this.deliveryTripRepository = deliveryTripRepository;
        this.tripStopRepository = tripStopRepository;
        this.outletAllocationRepository = outletAllocationRepository;
        this.outletAllocationItemRepository = outletAllocationItemRepository;
        this.agencyManagerRepository = agencyManagerRepository;
        this.agentRepository = agentRepository;
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.retailOutletRepository = retailOutletRepository;
        this.operationalAreaRepository = operationalAreaRepository;
        this.agencyInventoryRepository = agencyInventoryRepository;
    }

    // ===================== read =====================

    /** Today's trips: the agent's own, or all of the manager's agency. */
    @Transactional(readOnly = true)
    public List<TripResponse> getTodayTrips(CustomUserDetails userDetails) {
        UUID userId = userDetails.getUserId();
        Role role = userDetails.getUser().getRole();
        LocalDate today = AppTime.today();

        List<DeliveryTrip> trips;
        if (role == Role.AGENT) {
            trips = deliveryTripRepository.findByAgentIdAndTripDate(userId, today);
        } else if (role == Role.AGENCY_MANAGER) {
            AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));
            trips = deliveryTripRepository.findByAgencyIdAndTripDateAndStatusIn(
                    agencyManager.getAgencyId(), today, Arrays.asList(DeliveryTripStatus.values())
            );
        } else {
            throw new AccessDeniedException("You are not authorized to access trips");
        }
        return toResponses(trips);
    }

    /** The manager's trips: one date, or all (newest first) when no date is given. */
    @Transactional(readOnly = true)
    public List<TripResponse> listTrips(LocalDate date, CustomUserDetails user) {
        UUID agencyId = findManagerAgencyId(user);
        List<DeliveryTrip> trips = (date == null)
                ? deliveryTripRepository.findByAgencyIdOrderByTripDateDesc(agencyId)
                : deliveryTripRepository.findByAgencyIdAndTripDateAndStatusIn(
                        agencyId, date, Arrays.asList(DeliveryTripStatus.values()));
        return toResponses(trips);
    }

    /** One trip with its stops and items. Managers see their agency's trips; agents see their own. */
    @Transactional(readOnly = true)
    public TripResponse getTrip(UUID tripId, CustomUserDetails user) {
        DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found"));

        Role role = user.getUser().getRole();
        if (role == Role.AGENT) {
            if (!user.getUserId().equals(trip.getAgentId())) {
                throw new AccessDeniedException("This trip is assigned to another agent");
            }
        } else if (role == Role.AGENCY_MANAGER) {
            requireSameAgency(trip.getAgencyId(), findManagerAgencyId(user), "Trip");
        } else {
            throw new AccessDeniedException("You are not authorized to access trips");
        }
        return toResponses(List.of(trip)).get(0);
    }

    // ===================== create =====================

    /**
     * Creates a delivery trip: assigns the agent, vehicle and optional driver, and plans
     * the shops in the order given with what each shop gets. Stock is checked, not reserved;
     * it goes down when the agent delivers.
     */
    @Transactional
    public TripResponse createTrip(CreateTripRequest request, CustomUserDetails user) {
        UUID agencyId = findManagerAgencyId(user);

        // 1. Rules on the request itself (no database needed)
        validateTripDate(request.tripDate());
        validateStops(request.stops());

        // 2. Every resource and shop must belong to this agency
        requireAgentOfAgency(request.agentId(), agencyId);
        requireUsableVehicle(request.vehicleId(), agencyId);
        if (request.driverId() != null) {
            requireActiveDriver(request.driverId(), agencyId);
        }
        request.stops().forEach(stop -> requireOutletOfAgency(stop.outletId(), agencyId));

        // 3. Enough stock for everything on the trip
        requireEnoughStock(agencyId, request.stops());

        // 4. Save: trip → stops → one allocation per stop → its items (in foreign key order)
        DeliveryTrip trip = new DeliveryTrip();
        trip.setAgencyId(agencyId);
        trip.setAgentId(request.agentId());
        trip.setVehicleId(request.vehicleId());
        trip.setDriverId(request.driverId());
        trip.setScheduledBy(user.getUserId());
        trip.setTripDate(request.tripDate());
        trip.setStatus(DeliveryTripStatus.PLANNED);
        deliveryTripRepository.save(trip);

        List<CreateTripStopRequest> orderedStops = request.stops().stream()
                .sorted(Comparator.comparing(CreateTripStopRequest::stopSequence))
                .toList();

        List<TripStopResponse> stopResponses = orderedStops.stream()
                .map(stopRequest -> saveStop(trip.getTripId(), stopRequest, user.getUserId()))
                .toList();

        return TripMapper.toResponse(trip, stopResponses);
    }

    // ===================== helpers: saving =====================

    private TripStopResponse saveStop(UUID tripId, CreateTripStopRequest stopRequest, UUID managerId) {
        TripStop stop = new TripStop();
        stop.setTripId(tripId);
        stop.setOutletId(stopRequest.outletId());
        stop.setStopSequence(stopRequest.stopSequence());
        stop.setPlannedArrivalAt(stopRequest.plannedArrivalAt());
        stop.setStatus(TripStopStatus.PENDING);
        tripStopRepository.save(stop);

        OutletAllocation allocation = new OutletAllocation();
        allocation.setOutletId(stopRequest.outletId());
        allocation.setTripStopId(stop.getTripStopId());
        allocation.setCreatedBy(managerId);
        allocation.setStatus(OutletAllocationStatus.CONFIRMED);
        outletAllocationRepository.save(allocation);

        List<TripItemResponse> items = stopRequest.items().stream()
                .map(itemRequest -> {
                    OutletAllocationItem item = new OutletAllocationItem();
                    item.setAllocationId(allocation.getAllocationId());
                    item.setProductId(itemRequest.productId());
                    item.setAllocatedQty(itemRequest.quantity());
                    item.setDeliveredQty(0);
                    return TripMapper.toItemResponse(outletAllocationItemRepository.save(item));
                })
                .toList();

        return TripMapper.toStopResponse(stop, items);
    }

    /** Builds responses with stops and items, using one query per table (not one per trip). */
    private List<TripResponse> toResponses(List<DeliveryTrip> trips) {
        if (trips.isEmpty()) {
            return List.of();
        }
        List<UUID> tripIds = trips.stream().map(DeliveryTrip::getTripId).toList();
        List<TripStop> stops = tripStopRepository.findByTripIdIn(tripIds);

        Map<UUID, List<TripItemResponse>> itemsByStop = loadItemsByStop(stops);

        Map<UUID, List<TripStopResponse>> stopsByTrip = stops.stream()
                .sorted(Comparator.comparing(TripStop::getStopSequence))
                .collect(Collectors.groupingBy(
                        TripStop::getTripId,
                        Collectors.mapping(
                                stop -> TripMapper.toStopResponse(
                                        stop, itemsByStop.getOrDefault(stop.getTripStopId(), List.of())),
                                Collectors.toList()
                        )
                ));

        return trips.stream()
                .map(trip -> TripMapper.toResponse(trip, stopsByTrip.getOrDefault(trip.getTripId(), List.of())))
                .toList();
    }

    private Map<UUID, List<TripItemResponse>> loadItemsByStop(List<TripStop> stops) {
        if (stops.isEmpty()) {
            return Map.of();
        }
        List<OutletAllocation> allocations = outletAllocationRepository.findByTripStopIdIn(
                stops.stream().map(TripStop::getTripStopId).toList()
        );
        if (allocations.isEmpty()) {
            return Map.of();
        }
        Map<UUID, UUID> stopIdByAllocation = allocations.stream()
                .collect(Collectors.toMap(OutletAllocation::getAllocationId, OutletAllocation::getTripStopId));

        return outletAllocationItemRepository.findByAllocationIdIn(stopIdByAllocation.keySet()).stream()
                .collect(Collectors.groupingBy(
                        item -> stopIdByAllocation.get(item.getAllocationId()),
                        Collectors.mapping(TripMapper::toItemResponse, Collectors.toList())
                ));
    }

    // ===================== helpers: request rules =====================

    private void validateTripDate(LocalDate tripDate) {
        if (tripDate.isBefore(AppTime.today())) {
            throw new BadRequestException("tripDate cannot be in the past");
        }
    }

    /** Stop numbers must be exactly 1, 2, 3 ...; no shop twice; no product twice in one stop. */
    private void validateStops(List<CreateTripStopRequest> stops) {
        Set<Integer> sequences = stops.stream().map(CreateTripStopRequest::stopSequence).collect(Collectors.toSet());
        for (int expected = 1; expected <= stops.size(); expected++) {
            if (!sequences.contains(expected)) {
                throw new BadRequestException("stopSequence must be 1 to " + stops.size() + " with no gaps or repeats");
            }
        }

        Set<UUID> outlets = new HashSet<>();
        for (CreateTripStopRequest stop : stops) {
            if (!outlets.add(stop.outletId())) {
                throw new BadRequestException("Outlet " + stop.outletId() + " is listed more than once");
            }
            Set<UUID> products = new HashSet<>();
            for (TripItemRequest item : stop.items()) {
                if (!products.add(item.productId())) {
                    throw new BadRequestException(
                            "Product " + item.productId() + " is listed twice in stop " + stop.stopSequence());
                }
            }
        }
    }

    // ===================== helpers: ownership and availability =====================

    private UUID findManagerAgencyId(CustomUserDetails user) {
        return agencyManagerRepository.findById(user.getUserId())
                .map(AgencyManager::getAgencyId)
                .orElseThrow(() -> new AccessDeniedException("Agency manager profile not found"));
    }

    private void requireAgentOfAgency(UUID agentId, UUID agencyId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found"));
        requireSameAgency(agent.getAgencyId(), agencyId, "Agent");
    }

    private void requireUsableVehicle(UUID vehicleId, UUID agencyId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        requireSameAgency(vehicle.getAgencyId(), agencyId, "Vehicle");

        // ON_TRIP is allowed: the trip may be for a later day
        if (!vehicle.isActive() || UNUSABLE_VEHICLE_STATUSES.contains(vehicle.getOperationalStatus())) {
            throw new ConflictException("Vehicle is " + vehicle.getOperationalStatus() + " and cannot be planned");
        }
    }

    private void requireActiveDriver(UUID driverId, UUID agencyId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found"));
        requireSameAgency(driver.getAgencyId(), agencyId, "Driver");
        if (!driver.isActive()) {
            throw new ConflictException("Driver is not active");
        }
    }

    /** A shop belongs to an operational area, and the area belongs to an agency. */
    private void requireOutletOfAgency(UUID outletId, UUID agencyId) {
        RetailOutlet outlet = retailOutletRepository.findById(outletId)
                .orElseThrow(() -> new ResourceNotFoundException("Outlet " + outletId + " not found"));
        UUID outletAgencyId = operationalAreaRepository.findById(outlet.getAreaId())
                .map(OperationalArea::getAgencyId)
                .orElseThrow(() -> new ResourceNotFoundException("Area of outlet " + outletId + " not found"));
        requireSameAgency(outletAgencyId, agencyId, "Outlet " + outlet.getOutletName());
        if (!outlet.isActive()) {
            throw new ConflictException("Outlet " + outlet.getOutletName() + " is not active");
        }
    }

    /** Total quantity per product across all stops must fit in the free stock (on hand − reserved). */
    private void requireEnoughStock(UUID agencyId, List<CreateTripStopRequest> stops) {
        Map<UUID, Integer> neededByProduct = new HashMap<>();
        stops.forEach(stop -> stop.items().forEach(item ->
                neededByProduct.merge(item.productId(), item.quantity(), Integer::sum)));

        neededByProduct.forEach((productId, needed) -> {
            int available = agencyInventoryRepository.findByAgencyIdAndProductId(agencyId, productId)
                    .map(this::freeStock)
                    .orElse(0);
            if (needed > available) {
                throw new ConflictException(
                        "Not enough stock of product " + productId + ": needed " + needed + ", available " + available);
            }
        });
    }

    private int freeStock(AgencyInventory inventory) {
        return inventory.getQuantityOnHand() - inventory.getQuantityReserved();
    }

    private void requireSameAgency(UUID ownerAgencyId, UUID myAgencyId, String recordName) {
        if (!myAgencyId.equals(ownerAgencyId)) {
            throw new AccessDeniedException(recordName + " belongs to another agency");
        }
    }
}
