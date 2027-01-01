
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.auth.dto.AdminUserResponse;
import com.nexus.nexus_server.auth.dto.CreateAdminUserRequest;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.manufacturer.entity.ManufacturingAdmin;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private ManufacturingAdminRepository manufacturingAdminRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminUserService service;

    @BeforeEach
    void setUp() {
        service = new AdminUserService(
                appUserRepository,
                manufacturingAdminRepository,
                passwordEncoder
        );
    }

    @Test
    void createManufacturerAdmin_savesUserAndManufacturingAdminProfile() {
        UUID actorId = UUID.randomUUID();
        UUID generatedUserId = UUID.randomUUID();

        CreateAdminUserRequest request = new CreateAdminUserRequest(
                "Test Manufacturer Admin",
                "  ADMIN@EXAMPLE.COM ",
                "0771234567",
                "123456789V",
                "Password123"
        );

        when(appUserRepository.existsByEmail("admin@example.com"))
                .thenReturn(false);
        when(appUserRepository.existsByNic("123456789V"))
                .thenReturn(false);
        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");

        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> {
                    AppUser user = invocation.getArgument(0);
                    user.setUserId(generatedUserId);
                    return user;
                });

        AdminUserResponse response =
                service.createManufacturerAdmin(request, actorId);

        ArgumentCaptor<AppUser> userCaptor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(appUserRepository).saveAndFlush(userCaptor.capture());

        AppUser savedUser = userCaptor.getValue();

        assertEquals(generatedUserId, response.userId());
        assertEquals("Test Manufacturer Admin", savedUser.getFullName());
        assertEquals("admin@example.com", savedUser.getEmail());
        assertEquals("0771234567", savedUser.getContactNumber());
        assertEquals("123456789V", savedUser.getNic());
        assertEquals("encoded-password", savedUser.getPasswordHash());
        assertEquals(Role.MANUFACTURING_ADMIN, savedUser.getRole());
        assertEquals(AccountStatus.ACTIVE, savedUser.getAccountStatus());
        assertEquals(actorId, savedUser.getCreatedBy());
        assertTrue(savedUser.isMustChangePassword());

        ArgumentCaptor<ManufacturingAdmin> adminCaptor =
                ArgumentCaptor.forClass(ManufacturingAdmin.class);

        verify(manufacturingAdminRepository).save(adminCaptor.capture());

        ManufacturingAdmin savedAdmin = adminCaptor.getValue();

        assertEquals(generatedUserId, savedAdmin.getUserId());
        assertEquals(Role.MANUFACTURING_ADMIN, savedAdmin.getRole());
        assertEquals(actorId, savedAdmin.getCreatedBy());

        assertEquals(Role.MANUFACTURING_ADMIN, response.role());
        assertEquals(AccountStatus.ACTIVE, response.accountStatus());

        verify(passwordEncoder).encode("Password123");
    }

    @Test
    void createManufacturerAdmin_duplicateEmail_doesNotSaveRecords() {
        UUID actorId = UUID.randomUUID();

        CreateAdminUserRequest request = new CreateAdminUserRequest(
                "Test Manufacturer Admin",
                "ADMIN@example.com",
                "0771234567",
                "123456789V",
                "Password123"
        );

        when(appUserRepository.existsByEmail("admin@example.com"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> service.createManufacturerAdmin(request, actorId)
        );

        verify(appUserRepository, never()).saveAndFlush(any(AppUser.class));
        verify(manufacturingAdminRepository, never())
                .save(any(ManufacturingAdmin.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void reactivateManufacturerAdmin_inactiveUser_reactivatesAccount() {
        UUID userId = UUID.randomUUID();
        UUID deactivatedBy = UUID.randomUUID();

        AppUser user = new AppUser();
        user.setUserId(userId);
        user.setRole(Role.MANUFACTURING_ADMIN);
        user.setAccountStatus(AccountStatus.INACTIVE);
        user.setDeactivatedAt(OffsetDateTime.now());
        user.setDeactivatedBy(deactivatedBy);
        user.setFailedLoginAttempts(4);
        user.setLockedAt(OffsetDateTime.now());
        user.setTokenVersion(3);

        when(appUserRepository.findById(userId))
                .thenReturn(Optional.of(user));
        when(appUserRepository.saveAndFlush(user))
                .thenReturn(user);

        AdminUserResponse response =
                service.reactivateManufacturerAdmin(userId);

        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        assertNull(user.getDeactivatedAt());
        assertNull(user.getDeactivatedBy());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedAt());
        assertEquals(4, user.getTokenVersion());

        assertEquals(userId, response.userId());
        assertEquals(AccountStatus.ACTIVE, response.accountStatus());

        verify(appUserRepository).saveAndFlush(user);
    }

    @Test
    void reactivateManufacturerAdmin_activeUser_throwsConflict() {
        UUID userId = UUID.randomUUID();

        AppUser user = new AppUser();
        user.setUserId(userId);
        user.setRole(Role.MANUFACTURING_ADMIN);
        user.setAccountStatus(AccountStatus.ACTIVE);

        when(appUserRepository.findById(userId))
                .thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reactivateManufacturerAdmin(userId)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(appUserRepository, never()).saveAndFlush(any(AppUser.class));
    }

    @Test
    void reactivateManufacturerAdmin_nonManufacturerAdmin_throwsForbidden() {
        UUID userId = UUID.randomUUID();

        AppUser user = new AppUser();
        user.setUserId(userId);
        user.setRole(Role.AGENCY_MANAGER);
        user.setAccountStatus(AccountStatus.INACTIVE);

        when(appUserRepository.findById(userId))
                .thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reactivateManufacturerAdmin(userId)
        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode()
        );

        verify(appUserRepository, never()).saveAndFlush(any(AppUser.class));
    }
}
