package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseUserRequest;
import com.nexus.nexus_server.warehouse.dto.UpdateWarehouseUserRequest;
import com.nexus.nexus_server.warehouse.dto.WarehouseUserResponse;
import com.nexus.nexus_server.warehouse.entity.Warehouse;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class WarehouseUserService {

    private final AppUserRepository appUserRepository;
    private final WarehouseAdminRepository warehouseAdminRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;
    private final WarehouseRepository warehouseRepository;
    private final PasswordEncoder passwordEncoder;

    public WarehouseUserService(
            AppUserRepository appUserRepository,
            WarehouseAdminRepository warehouseAdminRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository,
            WarehouseRepository warehouseRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
        this.warehouseRepository = warehouseRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<WarehouseUserResponse> getAllWarehouseUsers() {

        List<AppUser> users = new ArrayList<>();

        users.addAll(
                appUserRepository.findAllByRoleOrderByCreatedAtDesc(
                        Role.WAREHOUSE_ADMIN
                )
        );

        users.addAll(
                appUserRepository.findAllByRoleOrderByCreatedAtDesc(
                        Role.WAREHOUSE_SUPERVISOR
                )
        );

        users.sort(
                Comparator.comparing(
                        AppUser::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        return users.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WarehouseUserResponse getWarehouseUser(UUID userId) {
        return toResponse(findWarehouseUser(userId));
    }

    public WarehouseUserResponse createWarehouseUser(
            CreateWarehouseUserRequest request,
            UUID actorId
    ) {
        validateCreateRequest(request);

        if (request.role() != Role.WAREHOUSE_ADMIN
                && request.role() != Role.WAREHOUSE_SUPERVISOR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only WAREHOUSE_ADMIN or WAREHOUSE_SUPERVISOR roles are allowed."
            );
        }

        if (appUserRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }

        if (request.nic() != null
                && !request.nic().isBlank()
                && appUserRepository.existsByNic(request.nic().trim().toUpperCase())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this NIC already exists."
            );
        }

        Warehouse warehouse = findActiveWarehouse(request.warehouseId());

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setContactNumber(request.contactNumber().trim());
        user.setNic(
                request.nic() == null || request.nic().isBlank()
                        ? null
                        : request.nic().trim().toUpperCase()
        );
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setCreatedBy(actorId);
        user.setFailedLoginAttempts(0);
        user.setTokenVersion(0);

        AppUser savedUser = appUserRepository.save(user);

        if (request.role() == Role.WAREHOUSE_ADMIN) {
            WarehouseAdmin warehouseAdmin = new WarehouseAdmin();
            warehouseAdmin.setUserId(savedUser.getUserId());
            warehouseAdmin.setWarehouseId(warehouse.getWarehouseId());
            warehouseAdminRepository.save(warehouseAdmin);
        } else {
            WarehouseSupervisor supervisor = new WarehouseSupervisor();
            supervisor.setUserId(savedUser.getUserId());
            supervisor.setWarehouseId(warehouse.getWarehouseId());
            warehouseSupervisorRepository.save(supervisor);
        }

        return toResponse(savedUser);
    }

    public WarehouseUserResponse updateWarehouseUser(
            UUID userId,
            UpdateWarehouseUserRequest request
    ) {
        AppUser user = findWarehouseUser(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reactivate this account before updating it."
            );
        }

        validateUpdateRequest(request);

        String email = request.email().trim().toLowerCase();

        if (appUserRepository.existsByEmailAndUserIdNot(email, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }

        Warehouse warehouse = findActiveWarehouse(request.warehouseId());

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setContactNumber(request.contactNumber().trim());

        if (user.getRole() == Role.WAREHOUSE_ADMIN) {
            WarehouseAdmin mapping = warehouseAdminRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Warehouse Admin mapping not found."
                    ));

            mapping.setWarehouseId(warehouse.getWarehouseId());
            warehouseAdminRepository.save(mapping);

        } else {
            WarehouseSupervisor mapping =
                    warehouseSupervisorRepository.findById(userId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Warehouse Supervisor mapping not found."
                            ));

            mapping.setWarehouseId(warehouse.getWarehouseId());
            warehouseSupervisorRepository.save(mapping);
        }

        return toResponse(appUserRepository.save(user));
    }

    public WarehouseUserResponse deactivateWarehouseUser(
            UUID userId,
            UUID actorId
    ) {
        AppUser user = findWarehouseUser(userId);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This account is already inactive."
            );
        }

        user.setAccountStatus(AccountStatus.INACTIVE);
        user.setDeactivatedAt(OffsetDateTime.now());
        user.setDeactivatedBy(actorId);
        user.setTokenVersion(user.getTokenVersion() + 1);

        return toResponse(appUserRepository.save(user));
    }

    public WarehouseUserResponse reactivateWarehouseUser(UUID userId) {
        AppUser user = findWarehouseUser(userId);

        if (user.getAccountStatus() != AccountStatus.INACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only inactive accounts can be reactivated."
            );
        }

        UUID warehouseId = getWarehouseId(user);

        findActiveWarehouse(warehouseId);

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setDeactivatedAt(null);
        user.setDeactivatedBy(null);
        user.setFailedLoginAttempts(0);
        user.setLockedAt(null);
        user.setTokenVersion(user.getTokenVersion() + 1);

        return toResponse(appUserRepository.save(user));
    }

    public UnlockAccountResponse unlockWarehouseUser(UUID userId) {
        AppUser user = findWarehouseUser(userId);

        if (user.getAccountStatus() != AccountStatus.LOCKED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This account is not locked."
            );
        }

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        user.setLockedAt(null);
        user.setTokenVersion(user.getTokenVersion() + 1);

        AppUser savedUser = appUserRepository.save(user);

        return new UnlockAccountResponse(
                "Warehouse account unlocked successfully.",
                savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getAccountStatus().name(),
                savedUser.getFailedLoginAttempts()
        );
    }

    private AppUser findWarehouseUser(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Warehouse user not found."
                ));

        if (user.getRole() != Role.WAREHOUSE_ADMIN
                && user.getRole() != Role.WAREHOUSE_SUPERVISOR) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Warehouse user not found."
            );
        }

        return user;
    }

    private Warehouse findActiveWarehouse(UUID warehouseId) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Warehouse not found."
                ));

        if (!warehouse.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign an inactive warehouse."
            );
        }

        return warehouse;
    }

    private UUID getWarehouseId(AppUser user) {
        if (user.getRole() == Role.WAREHOUSE_ADMIN) {
            return warehouseAdminRepository.findById(user.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Warehouse Admin mapping not found."
                    ))
                    .getWarehouseId();
        }

        return warehouseSupervisorRepository.findById(user.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Warehouse Supervisor mapping not found."
                ))
                .getWarehouseId();
    }

    private WarehouseUserResponse toResponse(AppUser user) {
        UUID warehouseId = getWarehouseId(user);
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assigned warehouse not found."
                ));

        return new WarehouseUserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getContactNumber(),
                user.getNic(),
                user.getRole(),
                user.getAccountStatus(),
                warehouse.getWarehouseId(),
                warehouse.getWarehouseName(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getDeactivatedAt(),
                user.isMustChangePassword()
        );
    }

    private void validateCreateRequest(CreateWarehouseUserRequest request) {
        if (request == null
                || isBlank(request.fullName())
                || isBlank(request.email())
                || isBlank(request.contactNumber())
                || isBlank(request.password())
                || request.role() == null
                || request.warehouseId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name, email, contact number, password, role and warehouse are required."
            );
        }

        if (request.fullName().trim().length() > 150
                || request.email().trim().length() > 150
                || request.contactNumber().trim().length() > 20
                || request.password().length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please check the supplied field lengths and password."
            );
        }

        if (!request.email().contains("@")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a valid email address."
            );
        }

        if (request.nic() != null && request.nic().trim().length() > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "NIC cannot exceed 12 characters."
            );
        }
    }

    private void validateUpdateRequest(UpdateWarehouseUserRequest request) {
        if (request == null
                || isBlank(request.fullName())
                || isBlank(request.email())
                || isBlank(request.contactNumber())
                || request.warehouseId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name, email, contact number and warehouse are required."
            );
        }

        if (request.fullName().trim().length() > 150
                || request.email().trim().length() > 150
                || request.contactNumber().trim().length() > 20
                || !request.email().contains("@")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please check the supplied field values."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}