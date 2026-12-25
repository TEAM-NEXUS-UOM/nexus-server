package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseUserRequest;
import com.nexus.nexus_server.warehouse.dto.UpdateWarehouseUserRequest;
import com.nexus.nexus_server.warehouse.dto.WarehouseUserResponse;
import com.nexus.nexus_server.warehouse.service.WarehouseUserService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/warehouse-users")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class WarehouseUserController {

    private final WarehouseUserService warehouseUserService;

    public WarehouseUserController(WarehouseUserService warehouseUserService) {
        this.warehouseUserService = warehouseUserService;
    }

    @GetMapping
    public ResponseEntity<List<WarehouseUserResponse>> getAllWarehouseUsers() {
        return ResponseEntity.ok(
                warehouseUserService.getAllWarehouseUsers()
        );
    }

    @GetMapping("/{userId}")
    public ResponseEntity<WarehouseUserResponse> getWarehouseUser(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                warehouseUserService.getWarehouseUser(userId)
        );
    }

    @PostMapping
    public ResponseEntity<WarehouseUserResponse> createWarehouseUser(
            @RequestBody CreateWarehouseUserRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        WarehouseUserResponse response =
                warehouseUserService.createWarehouseUser(
                        request,
                        currentUser.getUserId()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<WarehouseUserResponse> updateWarehouseUser(
            @PathVariable UUID userId,
            @RequestBody UpdateWarehouseUserRequest request
    ) {
        return ResponseEntity.ok(
                warehouseUserService.updateWarehouseUser(userId, request)
        );
    }

    @PatchMapping("/{userId}/deactivate")
    public ResponseEntity<WarehouseUserResponse> deactivateWarehouseUser(
            @PathVariable UUID userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(
                warehouseUserService.deactivateWarehouseUser(
                        userId,
                        currentUser.getUserId()
                )
        );
    }

    @PatchMapping("/{userId}/reactivate")
    public ResponseEntity<WarehouseUserResponse> reactivateWarehouseUser(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                warehouseUserService.reactivateWarehouseUser(userId)
        );
    }

    @PatchMapping("/{userId}/unlock")
    public ResponseEntity<UnlockAccountResponse> unlockWarehouseUser(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                warehouseUserService.unlockWarehouseUser(userId)
        );
    }
}