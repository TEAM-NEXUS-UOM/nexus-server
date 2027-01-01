
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.exception.LoginAttemptException;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.security.JwtService;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private AgencyManagerRepository agencyManagerRepository;

    @Mock
    private WarehouseAdminRepository warehouseAdminRepository;

    @Mock
    private WarehouseSupervisorRepository warehouseSupervisorRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                authenticationManager,
                jwtService,
                agencyManagerRepository,
                warehouseAdminRepository,
                warehouseSupervisorRepository,
                appUserRepository,
                passwordEncoder
        );
    }

    @Test
    void login_thirdFailedAttempt_returnsFinalAttemptWarning() {
        AppUser user = createUser(
                Role.MANUFACTURING_ADMIN,
                AccountStatus.ACTIVE,
                3
        );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        when(appUserRepository.incrementFailedLoginAttempts("user@example.com"))
                .thenReturn(1);

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        LoginAttemptException exception = assertThrows(
                LoginAttemptException.class,
                () -> authService.login(
                        new LoginRequest("user@example.com", "wrong-password")
                )
        );

        assertTrue(exception.getMessage().contains("One more failed attempt"));
        assertTrue(exception.getMessage().contains("Super Admin"));
    }

    @Test
    void login_fourthFailedAttempt_locksAccount() {
        AppUser user = createUser(
                Role.MANUFACTURING_ADMIN,
                AccountStatus.LOCKED,
                4
        );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        when(appUserRepository.incrementFailedLoginAttempts("user@example.com"))
                .thenReturn(1);

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        LoginAttemptException exception = assertThrows(
                LoginAttemptException.class,
                () -> authService.login(
                        new LoginRequest("user@example.com", "wrong-password")
                )
        );

        assertTrue(exception.getMessage().contains("account is locked"));
        assertEquals(AccountStatus.LOCKED, user.getAccountStatus());
    }

    @Test
    void login_alreadyLockedAccount_returnsLockedMessage() {
        AppUser user = createUser(
                Role.AGENCY_MANAGER,
                AccountStatus.LOCKED,
                4
        );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new LockedException("Account locked"));

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        LoginAttemptException exception = assertThrows(
                LoginAttemptException.class,
                () -> authService.login(
                        new LoginRequest("user@example.com", "password")
                )
        );

        assertTrue(exception.getMessage().contains("account is locked"));
        verify(appUserRepository, never())
                .incrementFailedLoginAttempts(any(String.class));
    }

    @Test
    void login_superAdminIsNotLockedByFailedLoginAttempts() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        when(appUserRepository.incrementFailedLoginAttempts("admin@example.com"))
                .thenReturn(0);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(
                        new LoginRequest("admin@example.com", "wrong-password")
                )
        );

        verify(appUserRepository)
                .incrementFailedLoginAttempts("admin@example.com");

        verify(appUserRepository, never())
                .resetFailedLoginAttempts(any(UUID.class));
    }

    @Test
    void login_successfulLogin_resetsFailedAttempts() {
        UUID userId = UUID.randomUUID();

        AppUser user = createUser(
                Role.MANUFACTURING_ADMIN,
                AccountStatus.ACTIVE,
                2
        );

        user.setUserId(userId);

        CustomUserDetails userDetails = new CustomUserDetails(user);

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);

        when(jwtService.generateToken(userDetails))
                .thenReturn("test-jwt-token");

        when(agencyManagerRepository.findById(userId))
                .thenReturn(Optional.empty());

        when(warehouseAdminRepository.findById(userId))
                .thenReturn(Optional.empty());

        when(warehouseSupervisorRepository.findById(userId))
                .thenReturn(Optional.empty());

        LoginResponse response = authService.login(
                new LoginRequest("user@example.com", "correct-password")
        );

        assertNotNull(response);

        verify(appUserRepository).resetFailedLoginAttempts(userId);
        verify(jwtService).generateToken(userDetails);
    }

    private AppUser createUser(
            Role role,
            AccountStatus status,
            int failedAttempts
    ) {
        AppUser user = new AppUser();

        user.setUserId(UUID.randomUUID());
        user.setFullName("Test User");
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(role);
        user.setAccountStatus(status);
        user.setFailedLoginAttempts(failedAttempts);

        return user;
    }
}
