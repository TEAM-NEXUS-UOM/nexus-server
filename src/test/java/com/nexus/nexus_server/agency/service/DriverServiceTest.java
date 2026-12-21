package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.CreateDriverRequest;
import com.nexus.nexus_server.agency.dto.DriverResponse;
import com.nexus.nexus_server.agency.dto.UpdateDriverRequest;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    private static final UUID MANAGER_ID = UUID.randomUUID();
    private static final UUID MY_AGENCY = UUID.randomUUID();
    private static final UUID DRIVER_ID = UUID.randomUUID();

    @Mock private DriverRepository driverRepository;
    @Mock private AgencyManagerRepository agencyManagerRepository;

    private DriverService service;

    @BeforeEach
    void setUp() {
        // Real AgencyContextService on a mocked repository, so the agency checks really run
        service = new DriverService(driverRepository, new AgencyContextService(agencyManagerRepository));
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    @Test
    void createDriver_newDriver_savesActiveDriverInMyAgency() {
        when(driverRepository.save(any(Driver.class))).thenAnswer(call -> call.getArgument(0));

        DriverResponse response = service.createDriver(createRequest("901234567v"), manager());

        assertEquals(MY_AGENCY, response.agencyId());
        assertEquals("901234567V", response.nic());   // stored in upper case
        assertTrue(response.active());
    }

    @Test
    void createDriver_nicAlreadyUsed_throwsConflict() {
        when(driverRepository.existsDriverByNic("901234567V")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createDriver(createRequest("901234567V"), manager()));
        verify(driverRepository, never()).save(any());
    }

    @Test
    void updateDriver_driverOfAnotherAgency_throwsAccessDenied() {
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver(UUID.randomUUID())));

        assertThrows(AccessDeniedException.class, () -> service.updateDriver(DRIVER_ID,
                new UpdateDriverRequest(null, null, null, null, null, false), manager()));
    }

    @Test
    void updateDriver_activeFalse_deactivatesAndKeepsOtherFields() {
        Driver driver = driver(MY_AGENCY);
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver));

        DriverResponse response = service.updateDriver(DRIVER_ID,
                new UpdateDriverRequest(null, null, null, null, null, false), manager());

        assertFalse(response.active());
        assertEquals("Saman Kumara", response.fullName());
    }

    @Test
    void updateDriver_expiredLicenceDate_throwsBadRequest() {
        when(driverRepository.findById(DRIVER_ID)).thenReturn(Optional.of(driver(MY_AGENCY)));

        assertThrows(BadRequestException.class, () -> service.updateDriver(DRIVER_ID,
                new UpdateDriverRequest(null, null, null, null, AppTime.today().minusDays(1), null), manager()));
    }

    // ---------- helpers ----------

    private CreateDriverRequest createRequest(String nic) {
        return new CreateDriverRequest("Kamal Silva", nic, "+94771234567", "Colombo",
                "B9988776", AppTime.today().plusYears(2));
    }

    private Driver driver(UUID agencyId) {
        Driver driver = new Driver();
        driver.setDriverId(DRIVER_ID);
        driver.setAgencyId(agencyId);
        driver.setFullName("Saman Kumara");
        driver.setLicenceNumber("B1234567");
        driver.setActive(true);
        return driver;
    }

    private CustomUserDetails manager() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }
}
