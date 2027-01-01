package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleType;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WarehouseTripServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();

    @Mock private ShipmentTripRepository shipmentTripRepository;
    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private DispatchAllocationItemRepository dispatchAllocationItemRepository;
    @Mock private AgencyOrderItemRepository agencyOrderItemRepository;
    @Mock private AgencyRepository agencyRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private DriverRepository driverRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private WarehouseAdminRepository warehouseAdminRepository;
    @Mock private WarehouseSupervisorRepository warehouseSupervisorRepository;
    @Mock private DispatchScheduleRepository dispatchScheduleRepository;

    private WarehouseTripService service;

    @BeforeEach
    void setUp() {
        service = new WarehouseTripService(shipmentTripRepository, dispatchAllocationRepository,
                dispatchAllocationItemRepository, agencyOrderItemRepository, agencyRepository,
                vehicleRepository, driverRepository, agentRepository,
                new WarehouseContextService(warehouseAdminRepository, warehouseSupervisorRepository), dispatchScheduleRepository);
    }

    @Test
    void listTrips_scheduled_returnsTripWithAgencyVehicleDriverAndItems() {
        givenWarehouseAdmin();
        UUID allocationId = UUID.randomUUID();
        UUID agencyId = UUID.randomUUID();
        OffsetDateTime slot = AppTime.now().plusHours(2);

        ShipmentTrip trip = new ShipmentTrip();
        trip.setShipmentTripId(UUID.randomUUID());
        trip.setDispatchAllocationId(allocationId);
        trip.setVehicleId(UUID.randomUUID());
        trip.setDriverId(UUID.randomUUID());
        trip.setAgentId(UUID.randomUUID());
        trip.setStatus(ShipmentTripStatus.SCHEDULED);
        when(shipmentTripRepository.findAllOfWarehouseByStatus(WAREHOUSE_ID, ShipmentTripStatus.SCHEDULED))
                .thenReturn(List.of(trip));

        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setDispatchAllocationId(allocationId);
        allocation.setAgencyId(agencyId);
        allocation.setLoadingBay("BAY-05");
        allocation.setPickupScheduledAt(slot);
        allocation.setStatus(DispatchAllocationStatus.ACCEPTED);
        when(dispatchAllocationRepository.findAllById(anyCollection())).thenReturn(List.of(allocation));

        Agency agency = new Agency();
        agency.setAgencyId(agencyId);
        agency.setAgencyName("Dev Agency");
        when(agencyRepository.findAllById(anyCollection())).thenReturn(List.of(agency));

        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(trip.getVehicleId());
        vehicle.setRegistrationNumber("WP CA-5566");
        vehicle.setVehicleType(VehicleType.LORRY);
        when(vehicleRepository.findAllById(anyCollection())).thenReturn(List.of(vehicle));

        Driver driver = new Driver();
        driver.setDriverId(trip.getDriverId());
        driver.setFullName("Kamal Silva");
        driver.setLicenceNumber("B5544332");
        when(driverRepository.findAllById(anyCollection())).thenReturn(List.of(driver));

        AppUser agentUser = new AppUser();
        agentUser.setFullName("Dev Agent");
        Agent agent = new Agent();
        agent.setUserId(trip.getAgentId());
        agent.setUser(agentUser);
        when(agentRepository.findAllById(anyCollection())).thenReturn(List.of(agent));

        Product product = new Product();
        product.setProductId(UUID.randomUUID());
        product.setProductName("Yoghurt");
        AgencyOrderItem orderItem = new AgencyOrderItem();
        orderItem.setOrderItemId(UUID.randomUUID());
        orderItem.setProduct(product);
        DispatchAllocationItem item = new DispatchAllocationItem();
        item.setAllocationItemId(UUID.randomUUID());
        item.setDispatchAllocationId(allocationId);
        item.setOrderItemId(orderItem.getOrderItemId());
        item.setAllocatedQty(80);
        when(dispatchAllocationItemRepository.findByDispatchAllocationIdIn(anyCollection())).thenReturn(List.of(item));
        when(agencyOrderItemRepository.findAllById(anyCollection())).thenReturn(List.of(orderItem));

        List<WarehouseShipmentTripResponse> result = service.listTrips(ShipmentTripStatus.SCHEDULED, user());

        assertEquals(1, result.size());
        WarehouseShipmentTripResponse response = result.get(0);
        assertEquals("Dev Agency", response.agencyName());
        assertEquals("WP CA-5566", response.vehicleRegistrationNumber());
        assertEquals("Kamal Silva", response.driverName());
        assertEquals("Dev Agent", response.agentName());
        assertEquals("BAY-05", response.loadingBay());
        assertEquals(slot, response.expectedPickupAt());
        assertEquals("Yoghurt", response.items().get(0).productName());
        assertEquals(80, response.items().get(0).allocatedQty());
    }

    @Test
    void listTrips_noStatus_usesAllTripsOfMyWarehouseAndSkipsLookupsWhenEmpty() {
        givenWarehouseAdmin();
        when(shipmentTripRepository.findAllOfWarehouse(WAREHOUSE_ID)).thenReturn(List.of());

        assertTrue(service.listTrips(null, user()).isEmpty());
        verifyNoInteractions(dispatchAllocationRepository, vehicleRepository, driverRepository);
    }

    @Test
    void listTrips_userWithoutWarehouse_throwsAccessDenied() {
        when(warehouseAdminRepository.findById(USER_ID)).thenReturn(Optional.empty());
        when(warehouseSupervisorRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.listTrips(null, user()));
    }

    private void givenWarehouseAdmin() {
        WarehouseAdmin admin = new WarehouseAdmin();
        admin.setUserId(USER_ID);
        admin.setWarehouseId(WAREHOUSE_ID);
        when(warehouseAdminRepository.findById(USER_ID)).thenReturn(Optional.of(admin));
    }

    private CustomUserDetails user() {
        AppUser appUser = new AppUser();
        appUser.setUserId(USER_ID);
        appUser.setRole(Role.WAREHOUSE_ADMIN);
        return new CustomUserDetails(appUser);
    }
}
