
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;

import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.auth.dto.ChangePasswordRequest;
import com.nexus.nexus_server.auth.dto.ChangePasswordResponse;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.exception.LoginAttemptException;
import com.nexus.nexus_server.auth.repository.AppUserRepository;

import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.security.JwtService;

import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AgencyManagerRepository agencyManagerRepository;
    private final WarehouseAdminRepository warehouseAdminRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AgencyManagerRepository agencyManagerRepository,
            WarehouseAdminRepository warehouseAdminRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.agencyManagerRepository = agencyManagerRepository;
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // User login
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.getPassword()
                    )
            );

        } catch (BadCredentialsException exception) {

            // Increment attempts for an existing eligible account.
            int updated =
                    appUserRepository.incrementFailedLoginAttempts(email);

            // Do not reveal whether an email exists.
            if (updated == 0) {
                throw new BadCredentialsException(
                        "Invalid email or password"
                );
            }

            AppUser user = appUserRepository.findByEmail(email)
                    .orElseThrow(() ->
                            new BadCredentialsException(
                                    "Invalid email or password"
                            )
                    );

            // Super Admin is exempt from lockout.
            if (user.getRole() == Role.SUPER_ADMIN) {
                throw new BadCredentialsException(
                        "Invalid email or password"
                );
            }

            // Account has reached the lockout threshold.
            if (user.getAccountStatus() == AccountStatus.LOCKED) {
                throw new LoginAttemptException(
                        getAccountLockedMessage(user.getRole())
                );
            }

            // Third failed attempt warning.
            if (user.getFailedLoginAttempts() == 3) {
                throw new LoginAttemptException(
                        getFinalAttemptWarning(user.getRole())
                );
            }

            throw new BadCredentialsException(
                    "Invalid email or password"
            );

        } catch (LockedException exception) {

            // Spring Security rejects already locked accounts.
            AppUser user = appUserRepository.findByEmail(email)
                    .orElseThrow(() ->
                            new BadCredentialsException(
                                    "Invalid email or password"
                            )
                    );

            if (user.getRole() != Role.SUPER_ADMIN
                    && user.getAccountStatus() == AccountStatus.LOCKED) {

                throw new LoginAttemptException(
                        getAccountLockedMessage(user.getRole())
                );
            }

            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        UUID userId = userDetails.getUserId();

        // Reset failed attempts after successful login.
        if (userDetails.getUser().getRole() != Role.SUPER_ADMIN) {
            appUserRepository.resetFailedLoginAttempts(userId);
        }

        String token = jwtService.generateToken(userDetails);

        return new LoginResponse(
                "Login successful",
                token,
                "Bearer",
                userId,
                userDetails.getFullName(),
                userDetails.getUsername(),
                userDetails.getUser().getRole().name(),
                findAgencyId(userId),
                findWarehouseId(userId),
                userDetails.getUser().isMustChangePassword()
        );
    }

    // Return the correct administrator contact based on the user role.
    private String getAccountLockedMessage(Role role) {

        return switch (role) {

            case AGENCY_MANAGER,
                 WAREHOUSE_ADMIN,
                 WAREHOUSE_SUPERVISOR ->
                    "Your account is locked. Please contact the Manufacturer Admin to unlock your account.";

            case MANUFACTURING_ADMIN ->
                    "Your account is locked. Please contact the Super Admin to unlock your account.";

            case SUPER_ADMIN ->
                    "Your account is locked. Please contact support.";

            default ->
                    "Your account is locked. Please contact your administrator.";
        };
    }

    // Show the correct administrator contact in the final-attempt warning.
    private String getFinalAttemptWarning(Role role) {

        String administrator = switch (role) {

            case AGENCY_MANAGER,
                 WAREHOUSE_ADMIN,
                 WAREHOUSE_SUPERVISOR -> "Manufacturer Admin";

            case MANUFACTURING_ADMIN -> "Super Admin";

            default -> "your administrator";
        };

        return "Incorrect password. One more failed attempt will lock your account. "
                + "Please contact the " + administrator
                + " if your account gets locked.";
    }

    // Change password of the currently authenticated user.
    @Transactional
    public ChangePasswordResponse changePassword(
            UUID userId,
            ChangePasswordRequest request
    ) {

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        // Verify current password.
        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        // Verify new password confirmation.
        if (!request.getNewPassword().equals(
                request.getConfirmPassword()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password and confirmation do not match"
            );
        }

        // Prevent reusing the current password.
        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from the current password"
            );
        }

        // Encode and update the new password.
        user.setPasswordHash(
                passwordEncoder.encode(request.getNewPassword())
        );

        // Mark the initial password change as completed.
        user.setMustChangePassword(false);

        // Invalidate all previously issued JWT tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        appUserRepository.save(user);

        return new ChangePasswordResponse(
                "Password changed successfully. Please log in again."
        );
    }

    // Find the agency assigned to an agency manager.
    private UUID findAgencyId(UUID userId) {
        return agencyManagerRepository.findById(userId)
                .map(AgencyManager::getAgencyId)
                .orElse(null);
    }

    // Find the warehouse assigned to an admin or supervisor.
    private UUID findWarehouseId(UUID userId) {
        return warehouseAdminRepository.findById(userId)
                .map(WarehouseAdmin::getWarehouseId)
                .or(() -> warehouseSupervisorRepository.findById(userId)
                        .map(WarehouseSupervisor::getWarehouseId))
                .orElse(null);
    }
}
