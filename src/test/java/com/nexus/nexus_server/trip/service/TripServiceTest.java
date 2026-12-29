package com.nexus.nexus_server.trip.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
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
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.CompletedTripSummaryResponse;
import com.nexus.nexus_server.trip.dto.CreateTripRequest;
import com.nexus.nexus_server.trip.dto.CreateTripStopRequest;
import com.nexus.nexus_server.trip.dto.TripItemRequest;
import com.nexus.nexus_server.trip.dto.TripDetailResponse;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.entity.OutletAllocation;
import com.nexus.nexus_server.trip.entity.OutletAllocationItem;
import com.nexus.nexus_server.trip.entity.TripStop;
import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import com.nexus.nexus_server.trip.repository.DeliveryIssueRepository;
import com.nexus.nexus_server.trip.repository.DeliveryTripRepository;
import com.nexus.nexus_server.trip.repository.OutletAllocationItemRepository;
import com.nexus.nexus_server.trip.repository.OutletAllocationRepository;
import com.nexus.nexus_server.trip.repository.TripStopRepository;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    private static final UUID MANAGER_ID = UUID.randomUUID();
    private static final UUID MY_AGENCY = UUID.randomUUID();
    private static final UUID OTHER_AGENCY = UUID.randomUUID();
    private static final UUID AGENT_ID = UUID.randomUUID();
    private static final UUID VEHICLE_ID = UUID.randomUUID();
    private static final UUID AREA_ID = UUID.randomUUID();
    private static final UUID OUTLET_1 = UUID.randomUUID();
    private static final UUID OUTLET_2 = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();

    @Mock private DeliveryTripRepository deliveryTripRepository;
    @Mock private TripStopRepository tripStopRepository;
    @Mock private OutletAllocationRepository outletAllocationRepository;
    @Mock private OutletAllocationItemRepository outletAllocationItemRepository;
    @Mock private AgencyManagerRepository agencyManagerRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private DriverRepository driverRepository;
    @Mock private RetailOutletRepository retailOutletRepository;
    @Mock private OperationalAreaRepository operationalAreaRepository;
    @Mock private AgencyInventoryRepository agencyInventoryRepository;
    @Mock private DeliveryIssueRepository deliveryIssueRepository;
    @Mock private ProductRepository productRepository;

    @InjectMocks private TripService service;

    @Test
    void createTrip_validRequest_savesTripWithStopsInOrder() {
        givenManager();
        givenAgent(MY_AGENCY);
        givenVehicle(VehicleStatus.AVAILABLE);
        givenOutlet(OUTLET_1);
        givenOutlet(OUTLET_2);
        givenStock(100);
        givenProduct(PRODUCT_ID, "Widget A");
        when(outletAllocationItemRepository.save(any(OutletAllocationItem.class)))
                .thenAnswer(call -> call.getArgument(0));

        // Stops sent out of order on purpose: the response must be in visit order
        TripResponse response = service.createTrip(request(List.of(stop(OUTLET_2, 2, 15), stop(OUTLET_1, 1, 20))),
                managerUser());

        assertEquals(DeliveryTripStatus.PLANNED, response.status());
        assertEquals(MANAGER_ID, response.scheduledBy());
        assertEquals(2, response.stops().size());
        assertEquals(OUTLET_1, response.stops().get(0).outletId());
        assertEquals(20, response.stops().get(0).items().get(0).allocatedQty());
        assertEquals("Widget A", response.stops().get(0).items().get(0).productName());
    }

    @Test
    void createTrip_agentFromAnotherAgency_throwsAccessDenied() {
        givenManager();
        givenAgent(OTHER_AGENCY);

        assertThrows(AccessDeniedException.class,
                () -> service.createTrip(request(List.of(stop(OUTLET_1, 1, 20))), managerUser()));
        verifyNoInteractions(deliveryTripRepository);
    }

    @Test
    void createTrip_gapInStopSequence_throwsBadRequest() {
        givenManager();

        assertThrows(BadRequestException.class,
                () -> service.createTrip(request(List.of(stop(OUTLET_1, 1, 20), stop(OUTLET_2, 3, 10))),
                        managerUser()));
    }

    @Test
    void createTrip_sameOutletTwice_throwsBadRequest() {
        givenManager();

        assertThrows(BadRequestException.class,
                () -> service.createTrip(request(List.of(stop(OUTLET_1, 1, 20), stop(OUTLET_1, 2, 10))),
                        managerUser()));
    }

    @Test
    void createTrip_tripDateInThePast_throwsBadRequest() {
        givenManager();
        var request = new CreateTripRequest(AGENT_ID, VEHICLE_ID, null, AppTime.today().minusDays(1),
                List.of(stop(OUTLET_1, 1, 20)));

        assertThrows(BadRequestException.class, () -> service.createTrip(request, managerUser()));
    }

    @Test
    void createTrip_vehicleUnderMaintenance_throwsConflict() {
        givenManager();
        givenAgent(MY_AGENCY);
        givenVehicle(VehicleStatus.UNDER_MAINTENANCE);

        assertThrows(ConflictException.class,
                () -> service.createTrip(request(List.of(stop(OUTLET_1, 1, 20))), managerUser()));
    }

    @Test
    void createTrip_notEnoughStockAcrossStops_throwsConflict() {
        givenManager();
        givenAgent(MY_AGENCY);
        givenVehicle(VehicleStatus.AVAILABLE);
        givenOutlet(OUTLET_1);
        givenOutlet(OUTLET_2);
        givenStock(30);   // 20 + 15 = 35 needed

        assertThrows(ConflictException.class,
                () -> service.createTrip(request(List.of(stop(OUTLET_1, 1, 20), stop(OUTLET_2, 2, 15))),
                        managerUser()));
        verifyNoInteractions(deliveryTripRepository);
    }

    // ---------- getTrip ----------

    @Test
    void getTrip_agentOfAnotherTrip_throwsAccessDenied() {
        UUID tripId = UUID.randomUUID();
        when(deliveryTripRepository.findById(tripId)).thenReturn(Optional.of(trip(tripId, MY_AGENCY, UUID.randomUUID())));

        assertThrows(AccessDeniedException.class, () -> service.getTrip(tripId, agentUser()));
    }

    @Test
    void getTrip_managerOfAnotherAgency_throwsAccessDenied() {
        UUID tripId = UUID.randomUUID();
        givenManager();
        when(deliveryTripRepository.findById(tripId)).thenReturn(Optional.of(trip(tripId, OTHER_AGENCY, AGENT_ID)));

        assertThrows(AccessDeniedException.class, () -> service.getTrip(tripId, managerUser()));
    }

    @Test
    void getTrip_ownTripAsAgent_returnsTrip() {
        UUID tripId = UUID.randomUUID();
        when(deliveryTripRepository.findById(tripId)).thenReturn(Optional.of(trip(tripId, MY_AGENCY, AGENT_ID)));
        when(tripStopRepository.findByTripIdOrderByStopSequenceAsc(tripId)).thenReturn(List.of());

        TripDetailResponse response = service.getTrip(tripId, agentUser());

        assertEquals(tripId, response.tripId());
    }

    @Test
    void getTrip_withStopsAndItems_includesProductName() {
        UUID tripId = UUID.randomUUID();
        UUID stopId = UUID.randomUUID();
        UUID allocationId = UUID.randomUUID();

        TripStop stop = new TripStop();
        stop.setTripStopId(stopId);
        stop.setTripId(tripId);
        stop.setOutletId(OUTLET_1);
        stop.setStopSequence(1);

        OutletAllocation allocation = new OutletAllocation();
        allocation.setAllocationId(allocationId);
        allocation.setTripStopId(stopId);

        OutletAllocationItem item = new OutletAllocationItem();
        item.setAllocationId(allocationId);
        item.setProductId(PRODUCT_ID);
        item.setAllocatedQty(12);
        item.setDeliveredQty(4);

        RetailOutlet outlet = new RetailOutlet();
        outlet.setOutletId(OUTLET_1);
        outlet.setOutletName("Corner Shop");

        when(deliveryTripRepository.findById(tripId)).thenReturn(Optional.of(trip(tripId, MY_AGENCY, AGENT_ID)));
        when(tripStopRepository.findByTripIdOrderByStopSequenceAsc(tripId)).thenReturn(List.of(stop));
        when(retailOutletRepository.findAllById(List.of(OUTLET_1))).thenReturn(List.of(outlet));
        when(outletAllocationRepository.findByTripStopIdIn(List.of(stopId))).thenReturn(List.of(allocation));
        when(outletAllocationItemRepository.findByAllocationIdIn(any())).thenReturn(List.of(item));
        givenProduct(PRODUCT_ID, "Milk Pack 1L");

        TripDetailResponse response = service.getTrip(tripId, agentUser());

        assertEquals(1, response.stops().size());
        assertEquals(1, response.stops().get(0).items().size());
        assertEquals(PRODUCT_ID, response.stops().get(0).items().get(0).productId());
        assertEquals("Milk Pack 1L", response.stops().get(0).items().get(0).productName());
        assertEquals(12, response.stops().get(0).items().get(0).allocatedQty());
        assertEquals(4, response.stops().get(0).items().get(0).deliveredQty());
    }

    private com.nexus.nexus_server.trip.entity.DeliveryTrip trip(UUID tripId, UUID agencyId, UUID agentId) {
        var trip = new com.nexus.nexus_server.trip.entity.DeliveryTrip();
        trip.setTripId(tripId);
        trip.setAgencyId(agencyId);
        trip.setAgentId(agentId);
        trip.setStatus(DeliveryTripStatus.PLANNED);
        return trip;
    }

    private CustomUserDetails agentUser() {
        AppUser user = new AppUser();
        user.setUserId(AGENT_ID);
        user.setRole(Role.AGENT);
        return new CustomUserDetails(user);
    }

    @Test
    void getCompletedTrips_agent_returnsOwnCompletedTripIdAndDate() {
        UUID tripId = UUID.randomUUID();
        var tripDate = AppTime.today().minusDays(1);
        DeliveryTrip trip = new DeliveryTrip();
        trip.setTripId(tripId);
        trip.setTripDate(tripDate);
        trip.setStatus(DeliveryTripStatus.COMPLETED);

        when(deliveryTripRepository.findByAgentIdAndStatusOrderByTripDateDesc(AGENT_ID, DeliveryTripStatus.COMPLETED))
                .thenReturn(List.of(trip));

        List<CompletedTripSummaryResponse> result = service.getCompletedTrips(agentUser());

        assertEquals(1, result.size());
        assertEquals(tripId, result.get(0).tripId());
        assertEquals(tripDate, result.get(0).tripDate());
    }

    @Test
    void getCompletedTrips_manager_returnsAgencyCompletedTripIdAndDate() {
        givenManager();
        UUID tripId = UUID.randomUUID();
        var tripDate = AppTime.today().minusDays(2);
        DeliveryTrip trip = new DeliveryTrip();
        trip.setTripId(tripId);
        trip.setTripDate(tripDate);
        trip.setStatus(DeliveryTripStatus.COMPLETED);

        when(deliveryTripRepository.findByAgencyIdAndStatusOrderByTripDateDesc(MY_AGENCY, DeliveryTripStatus.COMPLETED))
                .thenReturn(List.of(trip));

        List<CompletedTripSummaryResponse> result = service.getCompletedTrips(managerUser());

        assertEquals(1, result.size());
        assertEquals(tripId, result.get(0).tripId());
        assertEquals(tripDate, result.get(0).tripDate());
    }

    @Test
    void getCompletedTrips_unauthorizedRole_throwsAccessDenied() {
        AppUser user = new AppUser();
        user.setUserId(UUID.randomUUID());
        user.setRole(Role.MANUFACTURING_ADMIN);

        assertThrows(AccessDeniedException.class,
                () -> service.getCompletedTrips(new CustomUserDetails(user)));
        verifyNoInteractions(deliveryTripRepository);
    }

    // ---------- test data helpers ----------

    private CreateTripRequest request(List<CreateTripStopRequest> stops) {
        return new CreateTripRequest(AGENT_ID, VEHICLE_ID, null, AppTime.today().plusDays(1), stops);
    }

    private CreateTripStopRequest stop(UUID outletId, int sequence, int quantity) {
        return new CreateTripStopRequest(outletId, sequence, null, List.of(new TripItemRequest(PRODUCT_ID, quantity)));
    }

    private void givenManager() {
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    private void givenAgent(UUID agencyId) {
        Agent agent = new Agent();
        agent.setUserId(AGENT_ID);
        agent.setAgencyId(agencyId);
        when(agentRepository.findById(AGENT_ID)).thenReturn(Optional.of(agent));
    }

    private void givenVehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(VEHICLE_ID);
        vehicle.setAgencyId(MY_AGENCY);
        vehicle.setOperationalStatus(status);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
    }

    private void givenOutlet(UUID outletId) {
        RetailOutlet outlet = new RetailOutlet();
        outlet.setOutletId(outletId);
        outlet.setAreaId(AREA_ID);
        outlet.setOutletName("Shop");
        when(retailOutletRepository.findById(outletId)).thenReturn(Optional.of(outlet));

        OperationalArea area = new OperationalArea();
        area.setAreaId(AREA_ID);
        area.setAgencyId(MY_AGENCY);
        lenient().when(operationalAreaRepository.findById(AREA_ID)).thenReturn(Optional.of(area));
    }

    private void givenStock(int onHand) {
        AgencyInventory inventory = new AgencyInventory();
        inventory.setAgencyId(MY_AGENCY);
        inventory.setProductId(PRODUCT_ID);
        inventory.setQuantityOnHand(onHand);
        inventory.setQuantityReserved(0);
        when(agencyInventoryRepository.findByAgencyIdAndProductId(MY_AGENCY, PRODUCT_ID))
                .thenReturn(Optional.of(inventory));
    }

    private void givenProduct(UUID productId, String productName) {
        Product product = new Product();
        product.setProductId(productId);
        product.setProductName(productName);
        when(productRepository.findAllById(any())).thenReturn(List.of(product));
    }

    private CustomUserDetails managerUser() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }
}
