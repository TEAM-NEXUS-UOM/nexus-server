
package com.nexus.nexus_server.agency.controller;

import com.nexus.nexus_server.agency.dto.AgencyManagerResponse;
import com.nexus.nexus_server.agency.dto.CreateAgencyManagerRequest;
import com.nexus.nexus_server.agency.dto.UpdateAgencyManagerRequest;
import com.nexus.nexus_server.agency.service.AgencyManagerService;
import com.nexus.nexus_server.auth.dto.UnlockAccountResponse;
import com.nexus.nexus_server.security.CustomUserDetails;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/agency-managers")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class AgencyManagerController {

    private final AgencyManagerService agencyManagerService;

    public AgencyManagerController(
            AgencyManagerService agencyManagerService
    ) {
        this.agencyManagerService = agencyManagerService;
    }

    // Get all Agency Managers.
    @GetMapping
    public ResponseEntity<List<AgencyManagerResponse>> getAllAgencyManagers() {
        return ResponseEntity.ok(
                agencyManagerService.getAllAgencyManagers()
        );
    }

    // Get one Agency Manager.
    @GetMapping("/{userId}")
    public ResponseEntity<AgencyManagerResponse> getAgencyManager(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                agencyManagerService.getAgencyManager(userId)
        );
    }

    // Create an Agency Manager.
    @PostMapping
    public ResponseEntity<AgencyManagerResponse> createAgencyManager(
            @RequestBody CreateAgencyManagerRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        AgencyManagerResponse response =
                agencyManagerService.createAgencyManager(
                        request,
                        currentUser.getUserId()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Update an Agency Manager.
    @PutMapping("/{userId}")
    public ResponseEntity<AgencyManagerResponse> updateAgencyManager(
            @PathVariable UUID userId,
            @RequestBody UpdateAgencyManagerRequest request
    ) {
        return ResponseEntity.ok(
                agencyManagerService.updateAgencyManager(userId, request)
        );
    }

    // Deactivate an Agency Manager.
    @PatchMapping("/{userId}/deactivate")
    public ResponseEntity<AgencyManagerResponse> deactivateAgencyManager(
            @PathVariable UUID userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(
                agencyManagerService.deactivateAgencyManager(
                        userId,
                        currentUser.getUserId()
                )
        );
    }

    // Reactivate an Agency Manager.
    @PatchMapping("/{userId}/reactivate")
    public ResponseEntity<AgencyManagerResponse> reactivateAgencyManager(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                agencyManagerService.reactivateAgencyManager(userId)
        );
    }

    // Unlock a locked Agency Manager.
    @PatchMapping("/{userId}/unlock")
    public ResponseEntity<UnlockAccountResponse> unlockAgencyManager(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                agencyManagerService.unlockAgencyManager(userId)
        );
    }
}
