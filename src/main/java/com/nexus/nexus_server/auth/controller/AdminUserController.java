
package com.nexus.nexus_server.auth.controller;

import com.nexus.nexus_server.auth.dto.AdminUserResponse;
import com.nexus.nexus_server.auth.dto.CreateAdminUserRequest;
import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.auth.dto.UpdateAdminUserRequest;
import com.nexus.nexus_server.auth.service.AdminUserService;
import com.nexus.nexus_server.security.CustomUserDetails;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> getAllManufacturerAdmins() {
        return ResponseEntity.ok(
                adminUserService.getAllManufacturerAdmins()
        );
    }

    @GetMapping("/{userId}")
    public ResponseEntity<AdminUserResponse> getManufacturerAdmin(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                adminUserService.getManufacturerAdmin(userId)
        );
    }

    @PostMapping
    public ResponseEntity<AdminUserResponse> createManufacturerAdmin(
            @RequestBody CreateAdminUserRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        AdminUserResponse response =
                adminUserService.createManufacturerAdmin(
                        request,
                        currentUser.getUserId()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<AdminUserResponse> updateManufacturerAdmin(
            @PathVariable UUID userId,
            @RequestBody UpdateAdminUserRequest request
    ) {
        return ResponseEntity.ok(
                adminUserService.updateManufacturerAdmin(userId, request)
        );
    }

    @PatchMapping("/{userId}/deactivate")
    public ResponseEntity<AdminUserResponse> deactivateManufacturerAdmin(
            @PathVariable UUID userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(
                adminUserService.deactivateManufacturerAdmin(
                        userId,
                        currentUser.getUserId()
                )
        );
    }

    // Reactivate a previously deactivated Manufacturer Admin.
    @PatchMapping("/{userId}/reactivate")
    public ResponseEntity<AdminUserResponse> reactivateManufacturerAdmin(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                adminUserService.reactivateManufacturerAdmin(userId)
        );
    }

    @PatchMapping("/{userId}/unlock")
    public ResponseEntity<UnlockAccountResponse> unlockAccount(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                adminUserService.unlockAccount(userId)
        );
    }
}
