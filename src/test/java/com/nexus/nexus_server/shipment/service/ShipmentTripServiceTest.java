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
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.CreateShipmentTripRequest;
import com.nexus.nexus_server.shipment.dto.ShipmentTripResponse;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.dto.ReceivedStockLine;
import com.nexus.nexus_server.warehouse.service.AgencyStockService;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.shipment.dto.MarkShipmentArrivedRequest;
import com.nexus.nexus_server.shipment.dto.ReceivedItemRequest;
import com.nexus.nexus_server.shipment.dto.ShipmentArrivalResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipmentTripServiceTest {

    private static final UUID MANAGER_ID = UUID.fromString("00000000-0000-0000-0000-000000000005");
    private static final UUID MY_AGENCY = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID OTHER_AGENCY = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();
    private static final UUID VEHICLE_ID = UUID.randomUUID();
    private static final UUID DRIVER_ID = UUID.randomUUID();
    private static final UUID AGENT_ID = UUID.randomUUID();

    @Mock private ShipmentTripRepository shipmentTripRepository;
    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private DriverRepository driverRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private AgencyManagerRepository agencyManagerRepository;
    @Mock private VehiclePassService vehiclePassService;
    @Mock private DispatchAllocationService dispatchAllocationService;
    @Mock private AgencyStockService agencyStockService;

    @InjectMocks private ShipmentTripService service;

    // ---------- createShipmentTrip ----------

    @Test
    void createShipmentTrip_validRequest_schedulesTripAndBooksVehicle() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE);
        givenManager();
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PENDING)));
        when(shipmentTripRepository.existsByDispatchAllocationId(ALLOCATION_ID)).thenReturn(false);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver()));
        when(agentRepository.findById(AGENT_ID)).thenReturn(Optional.of(agent(AccountStatus.ACTIVE)));
        when(shipmentTripRepository.save(any(ShipmentTrip.class))).thenAnswer(call -> call.getArgument(0));

        ShipmentTripResponse response = service.createShipmentTrip(request(), managerUser());

        assertEquals(ShipmentTripStatus.SCHEDULED, response.status());
        assertEquals(MANAGER_ID, response.scheduledBy());
        assertEquals(AGENT_ID, response.agentId());
        assertEquals(VehicleStatus.ON_TRIP, vehicle.getOperationalStatus());
        verify(vehiclePassService).requestPass(any(ShipmentTrip.class), any(DispatchAllocation.class));
    }

    @Test
    void createShipmentTrip_allocationFromAnotherAgency_throwsAccessDenied() {
        givenManager();
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(OTHER_AGENCY, DispatchAllocationStatus.PENDING)));

        assertThrows(AccessDeniedException.class, () -> service.createShipmentTrip(request(), managerUser()));
        verify(shipmentTripRepository, never()).save(any());
    }

    @Test
    void createShipmentTrip_allocationAlreadyPickedUp_throwsConflict() {
        givenManager();
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PICKED_UP)));

        assertThrows(ConflictException.class, () -> service.createShipmentTrip(request(), managerUser()));
    }

    @Test
    void createShipmentTrip_vehicleOnAnotherTrip_throwsConflict() {
        givenManager();
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PENDING)));
        when(shipmentTripRepository.existsByDispatchAllocationId(ALLOCATION_ID)).thenReturn(false);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle(VehicleStatus.ON_TRIP)));

        assertThrows(ConflictException.class, () -> service.createShipmentTrip(request(), managerUser()));
    }

    @Test
    void createShipmentTrip_inactiveAgent_throwsConflict() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE);
        givenManager();
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.ACCEPTED)));
        when(shipmentTripRepository.existsByDispatchAllocationId(ALLOCATION_ID)).thenReturn(false);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver()));
        when(agentRepository.findById(AGENT_ID)).thenReturn(Optional.of(agent(AccountStatus.INACTIVE)));

        assertThrows(ConflictException.class, () -> service.createShipmentTrip(request(), managerUser()));
        verify(shipmentTripRepository, never()).save(any());
        assertEquals(VehicleStatus.AVAILABLE, vehicle.getOperationalStatus());
        verifyNoInteractions(vehiclePassService);
    }

    // ---------- markPickedUp ----------

    @Test
    void markPickedUp_scheduledTrip_becomesInTransit() {
        ShipmentTrip trip = trip(ShipmentTripStatus.SCHEDULED);
        when(shipmentTripRepository.findById(trip.getShipmentTripId())).thenReturn(Optional.of(trip));

        service.markPickedUp(trip.getShipmentTripId());

        assertEquals(ShipmentTripStatus.IN_TRANSIT, trip.getStatus());
        assertNotNull(trip.getPickedUpAt());
    }

    @Test
    void markPickedUp_tripAlreadyInTransit_throwsConflict() {
        ShipmentTrip trip = trip(ShipmentTripStatus.IN_TRANSIT);
        when(shipmentTripRepository.findById(trip.getShipmentTripId())).thenReturn(Optional.of(trip));

        assertThrows(ConflictException.class, () -> service.markPickedUp(trip.getShipmentTripId()));
    }

    // ---------- listShipmentTrips ----------

    @Test
    void listShipmentTrips_returnsTripsOfMyAgency() {
        givenManager();
        when(shipmentTripRepository.findAllOfAgency(MY_AGENCY)).thenReturn(List.of(trip(ShipmentTripStatus.SCHEDULED)));

        List<com.nexus.nexus_server.shipment.dto.ShipmentTripResponse> trips = service.listShipmentTrips(managerUser());

        assertEquals(1, trips.size());
        assertEquals(ShipmentTripStatus.SCHEDULED, trips.get(0).status());
    }

    // ---------- markArrived ----------

    @Test
    void markArrived_tripInTransit_receivesStockAndFreesVehicle() {
        UUID productId = UUID.randomUUID();
        ShipmentTrip trip = arrivingTrip(ShipmentTripStatus.IN_TRANSIT);
        Vehicle vehicle = vehicle(VehicleStatus.ON_TRIP);
        givenManager();
        when(shipmentTripRepository.findById(trip.getShipmentTripId())).thenReturn(Optional.of(trip));
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PICKED_UP)));
        when(dispatchAllocationService.markDelivered(ALLOCATION_ID, MY_AGENCY, Map.of()))
                .thenReturn(List.of(new ReceivedStockLine(productId, 50)));
        when(agencyStockService.addStock(MY_AGENCY, productId, 50,
                AgencyStockService.REFERENCE_DISPATCH_ALLOCATION, ALLOCATION_ID, MANAGER_ID)).thenReturn(150);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));

        ShipmentArrivalResponse response = service.markArrived(trip.getShipmentTripId(), null, managerUser());

        assertEquals(ShipmentTripStatus.ARRIVED, response.trip().status());
        assertNotNull(trip.getArrivedAt());
        assertEquals(150, response.stockAdded().get(0).quantityOnHand());
        assertEquals(VehicleStatus.AVAILABLE, vehicle.getOperationalStatus());
    }

    @Test
    void markArrived_tripStillScheduled_throwsConflict() {
        ShipmentTrip trip = arrivingTrip(ShipmentTripStatus.SCHEDULED);
        givenManager();
        when(shipmentTripRepository.findById(trip.getShipmentTripId())).thenReturn(Optional.of(trip));
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PENDING)));

        assertThrows(ConflictException.class,
                () -> service.markArrived(trip.getShipmentTripId(), null, managerUser()));
        verifyNoInteractions(agencyStockService);
    }

    @Test
    void markArrived_sameItemListedTwice_throwsBadRequest() {
        UUID itemId = UUID.randomUUID();
        ShipmentTrip trip = arrivingTrip(ShipmentTripStatus.IN_TRANSIT);
        givenManager();
        when(shipmentTripRepository.findById(trip.getShipmentTripId())).thenReturn(Optional.of(trip));
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(MY_AGENCY, DispatchAllocationStatus.PICKED_UP)));
        var request = new MarkShipmentArrivedRequest(List.of(
                new ReceivedItemRequest(itemId, 10),
                new ReceivedItemRequest(itemId, 5)
        ));

        assertThrows(BadRequestException.class,
                () -> service.markArrived(trip.getShipmentTripId(), request, managerUser()));
    }

    private ShipmentTrip arrivingTrip(ShipmentTripStatus status) {
        ShipmentTrip trip = new ShipmentTrip();
        trip.setShipmentTripId(UUID.randomUUID());
        trip.setDispatchAllocationId(ALLOCATION_ID);
        trip.setVehicleId(VEHICLE_ID);
        trip.setStatus(status);
        return trip;
    }

    // ---------- test data helpers ----------

    private void givenManager() {
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    private CreateShipmentTripRequest request() {
        return new CreateShipmentTripRequest(ALLOCATION_ID, VEHICLE_ID, DRIVER_ID, AGENT_ID, null);
    }

    private DispatchAllocation allocation(UUID agencyId, DispatchAllocationStatus status) {
        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setDispatchAllocationId(ALLOCATION_ID);
        allocation.setAgencyId(agencyId);
        allocation.setStatus(status);
        return allocation;
    }

    private Vehicle vehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(VEHICLE_ID);
        vehicle.setAgencyId(MY_AGENCY);
        vehicle.setOperationalStatus(status);
        return vehicle;
    }

    private Driver driver() {
        Driver driver = new Driver();
        driver.setDriverId(DRIVER_ID);
        driver.setAgencyId(MY_AGENCY);
        return driver;
    }

    private Agent agent(AccountStatus status) {
        AppUser user = new AppUser();
        user.setAccountStatus(status);
        Agent agent = new Agent();
        agent.setUserId(AGENT_ID);
        agent.setAgencyId(MY_AGENCY);
        agent.setUser(user);
        return agent;
    }

    private ShipmentTrip trip(ShipmentTripStatus status) {
        ShipmentTrip trip = new ShipmentTrip();
        trip.setShipmentTripId(UUID.randomUUID());
        trip.setStatus(status);
        return trip;
    }

    private CustomUserDetails managerUser() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }
}