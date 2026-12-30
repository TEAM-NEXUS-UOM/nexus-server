package com.nexus.nexus_server.shipment.service;

import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import com.nexus.nexus_server.shipment.repository.VehiclePassRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class VehiclePassServiceTest {

    @Mock
    private VehiclePassRepository vehiclePassRepository;
    @InjectMocks private VehiclePassService vehiclePassService;

    @BeforeEach
    void setUp(){
        lenient().when(vehiclePassRepository.save(any(VehiclePass.class)))
        .thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void requestPass_newTrip_createsRequestedPassForTripAgent(){
        ShipmentTrip trip = trip(null);

        VehiclePass pass = vehiclePassService.requestPass(trip,allocation(null));

        assertEquals(trip.getShipmentTripId(), pass.getShipmentTripId());
        assertEquals(trip.getAgentId(),pass.getAgentId());
        assertEquals(VehiclePassStatus.REQUESTED, pass.getStatus());
        assertTrue(pass.getPassNumber().matches("VP-\\d{8}-[0-9A-F]{6}"));

    }

    @Test
    void requestPass_tripHasPickupTime_usesTripDate(){
        OffsetDateTime tripTime = AppTime.now().plusDays(2);

        VehiclePass pass = vehiclePassService.requestPass(trip(tripTime), allocation(AppTime.now().plusDays(5)));

        assertEquals(AppTime.toBusinessDate(tripTime),pass.getValidOn());
    }

    @Test
    void requestPass_onlyAllocationHasPickupTime_usesAllocationDate(){
        OffsetDateTime slot = AppTime.now().plusDays(3);

        VehiclePass pass = vehiclePassService.requestPass(trip(null), allocation(slot));

        assertEquals(AppTime.toBusinessDate(slot), pass.getValidOn());
    }



    @Test
    void requireVerifiedPass_uncheckedPass_throwsConflict() {
        UUID tripId = UUID.randomUUID();
        VehiclePass pass = new VehiclePass();
        pass.setStatus(VehiclePassStatus.ISSUED);
        when(vehiclePassRepository.findByShipmentTripId(tripId)).thenReturn(Optional.of(pass));

        assertThrows(ConflictException.class, () -> vehiclePassService.requireVerifiedPass(tripId));
    }

    @Test
    void requireVerifiedPass_usedPass_allowsPickup() {
        UUID tripId = UUID.randomUUID();
        VehiclePass pass = new VehiclePass();
        pass.setStatus(VehiclePassStatus.USED);
        when(vehiclePassRepository.findByShipmentTripId(tripId)).thenReturn(Optional.of(pass));

        assertDoesNotThrow(() -> vehiclePassService.requireVerifiedPass(tripId));
    }

    //test data helpers

    private ShipmentTrip trip(OffsetDateTime expectedPickupAt){

        ShipmentTrip trip = new ShipmentTrip();
        trip.setShipmentTripId(UUID.randomUUID());
        trip.setAgentId(UUID.randomUUID());
        trip.setExpectedPickupAt(expectedPickupAt);
        return trip;
    }

    private DispatchAllocation allocation(OffsetDateTime pickupScheduledAt){
        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setPickupScheduledAt(pickupScheduledAt);
        return allocation;
    }


}