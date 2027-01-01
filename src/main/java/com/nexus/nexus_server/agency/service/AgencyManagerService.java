
package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.AgencyManagerResponse;
import com.nexus.nexus_server.agency.dto.CreateAgencyManagerRequest;
import com.nexus.nexus_server.agency.dto.UpdateAgencyManagerRequest;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;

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
public class AgencyManagerService {

    private final AppUserRepository appUserRepository;
    private final AgencyManagerRepository agencyManagerRepository;
    private final AgencyRepository agencyRepository;
    private final PasswordEncoder passwordEncoder;

    public AgencyManagerService(
            AppUserRepository appUserRepository,
            AgencyManagerRepository agencyManagerRepository,
            AgencyRepository agencyRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.agencyManagerRepository = agencyManagerRepository;
        this.agencyRepository = agencyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Get all Agency Manager accounts.
    @Transactional(readOnly = true)
    public List<AgencyManagerResponse> getAllAgencyManagers() {
        return appUserRepository
                .findAllByRoleOrderByCreatedAtDesc(Role.AGENCY_MANAGER)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get one Agency Manager account.
    @Transactional(readOnly = true)
    public AgencyManagerResponse getAgencyManager(UUID userId) {
        return toResponse(findAgencyManager(userId));
    }

    // Create an Agency Manager account.
    @Transactional
    public AgencyManagerResponse createAgencyManager(
            CreateAgencyManagerRequest request,
            UUID actorId
    ) {
        String fullName = requiredText(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = requiredText(request.contactNumber(), "Contact number");
        String password = request.password();

        validateUserDetails(fullName, email, phone);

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

        Agency agency = findActiveAgency(request.agencyId());

        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setContactNumber(phone);
        user.setNic(nic);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.AGENCY_MANAGER);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setCreatedBy(actorId);
        user.setFailedLoginAttempts(0);
        user.setTokenVersion(0);

        // Save the user account first to generate its user ID.
        AppUser savedUser = appUserRepository.saveAndFlush(user);

        AgencyManager manager = new AgencyManager();
        manager.setUserId(savedUser.getUserId());
        manager.setRole(Role.AGENCY_MANAGER.name());
        manager.setAgencyId(agency.getAgencyId());

        AgencyManager savedManager = agencyManagerRepository.save(manager);

        return AgencyManagerResponse.from(
                savedUser,
                savedManager,
                agency
        );
    }

    // Update Agency Manager details and assigned agency.
    @Transactional
    public AgencyManagerResponse updateAgencyManager(
            UUID userId,
            UpdateAgencyManagerRequest request
    ) {
        AppUser user = findAgencyManager(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive accounts cannot be edited"
            );
        }

        AgencyManager manager = agencyManagerRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agency Manager details not found"
                ));

        String fullName = requiredText(request.fullName(), "Full name");
        String email = normalizeEmail(request.email());
        String phone = requiredText(request.contactNumber(), "Contact number");

        validateUserDetails(fullName, email, phone);

        if (!user.getEmail().equals(email)
                && appUserRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists"
            );
        }

        Agency agency = findActiveAgency(request.agencyId());

        user.setFullName(fullName);
        user.setEmail(email);
        user.setContactNumber(phone);

        manager.setAgencyId(agency.getAgencyId());

        AppUser savedUser = appUserRepository.saveAndFlush(user);
        AgencyManager savedManager = agencyManagerRepository.save(manager);

        return AgencyManagerResponse.from(
                savedUser,
                savedManager,
                agency
        );
    }

    // Deactivate an Agency Manager account.
    @Transactional
    public AgencyManagerResponse deactivateAgencyManager(
            UUID userId,
            UUID actorId
    ) {
        AppUser user = findAgencyManager(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is already inactive"
            );
        }

        user.setAccountStatus(AccountStatus.INACTIVE);
        user.setDeactivatedAt(OffsetDateTime.now());
        user.setDeactivatedBy(actorId);

        // Invalidate previously issued JWT tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        AppUser savedUser = appUserRepository.saveAndFlush(user);

        return toResponse(savedUser);
    }

    // Reactivate a previously deactivated Agency Manager.
    @Transactional
    public AgencyManagerResponse reactivateAgencyManager(UUID userId) {
        AppUser user = findAgencyManager(userId);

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

        // Invalidate previously issued JWT tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        AppUser savedUser = appUserRepository.saveAndFlush(user);

        return toResponse(savedUser);
    }

    // Unlock a locked Agency Manager account.
    @Transactional
    public UnlockAccountResponse unlockAgencyManager(UUID userId) {
        AppUser user = findAgencyManager(userId);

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

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        user.setLockedAt(null);

        // Invalidate previously issued JWT tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        appUserRepository.saveAndFlush(user);

        return new UnlockAccountResponse(
                "Agency Manager account unlocked successfully",
                user.getUserId(),
                user.getEmail(),
                AccountStatus.ACTIVE.name(),
                0
        );
    }

    // Find an Agency Manager account by user ID.
    private AppUser findAgencyManager(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        if (user.getRole() != Role.AGENCY_MANAGER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation is only available for Agency Manager accounts"
            );
        }

        return user;
    }

    // Find and validate an active agency.
    private Agency findActiveAgency(UUID agencyId) {
        if (agencyId == null) {
            throw badRequest("Agency is required");
        }

        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agency not found"
                ));

        if (!agency.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot assign an inactive agency"
            );
        }

        return agency;
    }

    // Convert an account into its response DTO.
    private AgencyManagerResponse toResponse(AppUser user) {
        AgencyManager manager = agencyManagerRepository.findById(user.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agency Manager details not found"
                ));

        Agency agency = agencyRepository.findById(manager.getAgencyId())
                .orElse(null);

        return AgencyManagerResponse.from(user, manager, agency);
    }

    // Validate user details.
    private void validateUserDetails(
            String fullName,
            String email,
            String phone
    ) {
        if (fullName.length() > 150) {
            throw badRequest("Full name cannot exceed 150 characters");
        }

        if (email.length() > 150 || !email.contains("@")) {
            throw badRequest("Please provide a valid email address");
        }

        if (phone.length() > 20) {
            throw badRequest("Contact number cannot exceed 20 characters");
        }
    }

    // Validate required text fields.
    private String requiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest(fieldName + " is required");
        }

        return value.trim();
    }

    // Normalize email before saving.
    private String normalizeEmail(String email) {
        return requiredText(email, "Email").toLowerCase(Locale.ROOT);
    }

    // Normalize optional NIC.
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

    // Create a bad request exception.
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
