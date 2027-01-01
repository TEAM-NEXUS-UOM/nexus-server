package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.shipment.service.ShipmentTripService;
import com.nexus.nexus_server.shipment.service.VehiclePassService;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationResponse;
import com.nexus.nexus_server.warehouse.entity.PickupConfirmation;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.PickupConfirmationRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PickupServiceTest {

    private static final UUID SUPERVISOR_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();
    private static final UUID TRIP_ID = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();

    @Mock private ShipmentTripRepository shipmentTripRepository;
    @Mock private ShipmentTripService shipmentTripService;
    @Mock private VehiclePassService vehiclePassService;
    @Mock private DispatchAllocationService dispatchAllocationService;
    @Mock private AgencyOrderRepository agencyOrderRepository;
    @Mock private PickupConfirmationRepository pickupConfirmationRepository;
    @Mock private WarehouseSupervisorRepository warehouseSupervisorRepository;

    @InjectMocks private PickupService service;

    @Test
    void confirmPickup_valid_updatesAllocationTripAndOrder() {
        givenSupervisor();
        givenTrip();
        when(pickupConfirmationRepository.findByShipmentTripId(TRIP_ID)).thenReturn(List.of());
        when(dispatchAllocationService.markPickedUp(ALLOCATION_ID, WAREHOUSE_ID, Map.of())).thenReturn(ORDER_ID);
        AgencyOrder order = new AgencyOrder();
        order.setStatus(AgencyOrderStatus.HANDED_OVER.name());
        when(agencyOrderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        PickupConfirmationResponse response = service.confirmPickup(TRIP_ID, null, supervisor());

        verify(vehiclePassService).requireVerifiedPass(TRIP_ID);
        verify(shipmentTripService).markPickedUp(TRIP_ID);
        verify(pickupConfirmationRepository).save(any(PickupConfirmation.class));
        assertEquals(AgencyOrderStatus.DISPATCHED.name(), response.orderStatus());
    }


    @Test
    void confirmPickup_passNotChecked_throwsConflictBeforeMarkingTripPickedUp() {
        givenSupervisor();
        givenTrip();
        when(pickupConfirmationRepository.findByShipmentTripId(TRIP_ID)).thenReturn(List.of());
        doThrow(new ConflictException("Check the vehicle pass before confirming pickup"))
                .when(vehiclePassService).requireVerifiedPass(TRIP_ID);

        assertThrows(ConflictException.class,
                () -> service.confirmPickup(TRIP_ID, null, supervisor()));

        verify(vehiclePassService).requireVerifiedPass(TRIP_ID);
        verifyNoInteractions(dispatchAllocationService);
        verify(shipmentTripService, never()).markPickedUp(TRIP_ID);
        verify(pickupConfirmationRepository, never()).save(any(PickupConfirmation.class));
    }

    @Test
    void confirmPickup_alreadyConfirmed_throwsConflict() {
        givenSupervisor();
        givenTrip();
        when(pickupConfirmationRepository.findByShipmentTripId(TRIP_ID)).thenReturn(List.of(new PickupConfirmation()));

        assertThrows(ConflictException.class, () -> service.confirmPickup(TRIP_ID, null, supervisor()));
        verifyNoInteractions(dispatchAllocationService, shipmentTripService);
    }

    @Test
    void confirmPickup_notASupervisor_throwsAccessDenied() {
        when(warehouseSupervisorRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.confirmPickup(TRIP_ID, null, supervisor()));
    }

    private void givenSupervisor() {
        WarehouseSupervisor supervisor = new WarehouseSupervisor();
        supervisor.setUserId(SUPERVISOR_ID);
        supervisor.setWarehouseId(WAREHOUSE_ID);
        when(warehouseSupervisorRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(supervisor));
    }

    private void givenTrip() {
        ShipmentTrip trip = new ShipmentTrip();
        trip.setShipmentTripId(TRIP_ID);
        trip.setDispatchAllocationId(ALLOCATION_ID);
        when(shipmentTripRepository.findById(TRIP_ID)).thenReturn(Optional.of(trip));
    }

    private CustomUserDetails supervisor() {
        AppUser user = new AppUser();
        user.setUserId(SUPERVISOR_ID);
        user.setRole(Role.WAREHOUSE_SUPERVISOR);
        return new CustomUserDetails(user);
    }
}
