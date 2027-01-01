
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.auth.dto.AdminUserResponse;
import com.nexus.nexus_server.auth.dto.CreateAdminUserRequest;
import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.auth.dto.UpdateAdminUserRequest;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.manufacturer.entity.ManufacturingAdmin;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AdminUserService {

    private final AppUserRepository appUserRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            AppUserRepository appUserRepository,
            ManufacturingAdminRepository manufacturingAdminRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllManufacturerAdmins() {
        return appUserRepository
                .findAllByRoleOrderByCreatedAtDesc(Role.MANUFACTURING_ADMIN)
                .stream()
                .map(AdminUserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getManufacturerAdmin(UUID userId) {
        return AdminUserResponse.from(findManufacturerAdmin(userId));
    }

    @Transactional
    public AdminUserResponse createManufacturerAdmin(
            CreateAdminUserRequest request,
            UUID actorId
    ) {
        String fullName = requiredText(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = requiredText(request.contactNumber(), "Contact number");
        String password = request.password();

        if (fullName.length() > 150) {
            throw badRequest("Full name cannot exceed 150 characters");
        }

        if (email.length() > 150 || !email.contains("@")) {
            throw badRequest("Please provide a valid email address");
        }

        if (phone.length() > 20) {
            throw badRequest("Contact number cannot exceed 20 characters");
        }

        if (password == null || password.length() < 8) {
            throw badRequest("Password must contain at least 8 characters");
        }

        if (appUserRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists"
            );
        }

        String nic = normalizeNic(request.nic());

        if (nic != null && appUserRepository.existsByNic(nic)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this NIC already exists"
            );
        }

        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setContactNumber(phone);
        user.setNic(nic);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.MANUFACTURING_ADMIN);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setCreatedBy(actorId);
        user.setFailedLoginAttempts(0);
        user.setTokenVersion(0);

        // Require the new user to change the temporary password at first login.
        user.setMustChangePassword(true);

        AppUser saved = appUserRepository.saveAndFlush(user);

        ManufacturingAdmin manufacturingAdmin = new ManufacturingAdmin();
        manufacturingAdmin.setUserId(saved.getUserId());
        manufacturingAdmin.setRole(Role.MANUFACTURING_ADMIN);
        manufacturingAdmin.setCreatedBy(actorId);

        manufacturingAdminRepository.save(manufacturingAdmin);

        return AdminUserResponse.from(saved);
    }

    @Transactional
    public AdminUserResponse updateManufacturerAdmin(
            UUID userId,
            UpdateAdminUserRequest request
    ) {
        AppUser user = findManufacturerAdmin(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive accounts cannot be edited"
            );
        }

        String fullName = requiredText(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = requiredText(request.contactNumber(), "Contact number");

        if (fullName.length() > 150) {
            throw badRequest("Full name cannot exceed 150 characters");
        }

        if (email.length() > 150 || !email.contains("@")) {
            throw badRequest("Please provide a valid email address");
        }

        if (phone.length() > 20) {
            throw badRequest("Contact number cannot exceed 20 characters");
        }

        if (!user.getEmail().equals(email)
                && appUserRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists"
            );
        }

        user.setFullName(fullName);
        user.setEmail(email);
        user.setContactNumber(phone);

        return AdminUserResponse.from(appUserRepository.saveAndFlush(user));
    }

    @Transactional
    public AdminUserResponse deactivateManufacturerAdmin(
            UUID userId,
            UUID actorId
    ) {
        AppUser user = findManufacturerAdmin(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is already inactive"
            );
        }

        user.setAccountStatus(AccountStatus.INACTIVE);
        user.setDeactivatedAt(OffsetDateTime.now());
        user.setDeactivatedBy(actorId);

        // Invalidate tokens that were issued before deactivation.
        user.setTokenVersion(user.getTokenVersion() + 1);

        return AdminUserResponse.from(appUserRepository.saveAndFlush(user));
    }

    // Reactivate a previously deactivated Manufacturer Admin.
    @Transactional
    public AdminUserResponse reactivateManufacturerAdmin(UUID userId) {
        AppUser user = findManufacturerAdmin(userId);

        if (user.getAccountStatus() != AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only inactive accounts can be reactivated"
            );
        }

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setDeactivatedAt(null);
        user.setDeactivatedBy(null);
        user.setFailedLoginAttempts(0);
        user.setLockedAt(null);

        // Invalidate tokens that were issued before reactivation.
        user.setTokenVersion(user.getTokenVersion() + 1);

        AppUser savedUser = appUserRepository.saveAndFlush(user);

        return AdminUserResponse.from(savedUser);
    }

    @Transactional
    public UnlockAccountResponse unlockAccount(UUID userId) {
        AppUser user = findManufacturerAdmin(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive accounts cannot be unlocked"
            );
        }

        if (user.getAccountStatus() != AccountStatus.LOCKED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is not locked"
            );
        }

        int updated = appUserRepository.unlockLockedAccount(userId);

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account could not be unlocked. Please check its current status"
            );
        }

        return new UnlockAccountResponse(
                "User account unlocked successfully",
                user.getUserId(),
                user.getEmail(),
                AccountStatus.ACTIVE.name(),
                0
        );
    }

    private AppUser findManufacturerAdmin(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        if (user.getRole() != Role.MANUFACTURING_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Super Admin can only manage Manufacturer Admin accounts"
            );
        }

        return user;
    }

    private String requiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest(fieldName + " is required");
        }

        return value.trim();
    }

    private String normalizeEmail(String email) {
        return requiredText(email, "Email").toLowerCase(Locale.ROOT);
    }

    private String normalizeNic(String nic) {
        if (nic == null || nic.isBlank()) {
            return null;
        }

        String normalized = nic.trim().toUpperCase(Locale.ROOT);

        if (normalized.length() > 12) {
            throw badRequest("NIC cannot exceed 12 characters");
        }

        return normalized;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
