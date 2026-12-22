package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.CreateVehicleRequest;
import com.nexus.nexus_server.agency.dto.UpdateVehicleRequest;
import com.nexus.nexus_server.agency.dto.VehicleResponse;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.enums.VehicleType;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    private static final UUID MANAGER_ID = UUID.randomUUID();
    private static final UUID MY_AGENCY = UUID.randomUUID();
    private static final UUID VEHICLE_ID = UUID.randomUUID();

    @Mock private VehicleRepository vehicleRepository;
    @Mock private AgencyManagerRepository agencyManagerRepository;

    private VehicleService service;

    @BeforeEach
    void setUp() {
        service = new VehicleService(vehicleRepository, new AgencyContextService(agencyManagerRepository));
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    @Test
    void createVehicle_newVehicle_startsAvailableWithUpperCaseRegistration() {
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(call -> call.getArgument(0));

        VehicleResponse response = service.createVehicle(
                new CreateVehicleRequest(" wp ab-1234 ", VehicleType.VAN, new BigDecimal("1500")), manager());

        assertEquals("WP AB-1234", response.registrationNumber());
        assertEquals(VehicleStatus.AVAILABLE, response.operationalStatus());
    }

    @Test
    void createVehicle_registrationAlreadyUsed_throwsConflict() {
        when(vehicleRepository.existsByRegistrationNumber("WP AB-1234")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createVehicle(
                new CreateVehicleRequest("WP AB-1234", VehicleType.VAN, new BigDecimal("1500")), manager()));
    }

    @Test
    void updateVehicle_vehicleOnTrip_cannotChangeStatus() {
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle(VehicleStatus.ON_TRIP)));

        assertThrows(ConflictException.class, () -> service.updateVehicle(VEHICLE_ID,
                new UpdateVehicleRequest(null, null, VehicleStatus.UNDER_MAINTENANCE, null), manager()));
    }

    @Test
    void updateVehicle_setOnTripByHand_throwsBadRequest() {
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE)));

        assertThrows(BadRequestException.class, () -> service.updateVehicle(VEHICLE_ID,
                new UpdateVehicleRequest(null, null, VehicleStatus.ON_TRIP, null), manager()));
    }

    @Test
    void updateVehicle_toMaintenance_changesStatus() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE);
        when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));

        VehicleResponse response = service.updateVehicle(VEHICLE_ID,
                new UpdateVehicleRequest(null, null, VehicleStatus.UNDER_MAINTENANCE, null), manager());

        assertEquals(VehicleStatus.UNDER_MAINTENANCE, response.operationalStatus());
    }

    // ---------- helpers ----------

    private Vehicle vehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(VEHICLE_ID);
        vehicle.setAgencyId(MY_AGENCY);
        vehicle.setRegistrationNumber("WP LB-4521");
        vehicle.setOperationalStatus(status);
        vehicle.setActive(true);
        return vehicle;
    }

    private CustomUserDetails manager() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }
}
