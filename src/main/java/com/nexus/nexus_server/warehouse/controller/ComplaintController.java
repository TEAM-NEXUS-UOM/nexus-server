package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.ComplaintResponse;
import com.nexus.nexus_server.warehouse.dto.CreateComplaintRequest;
import com.nexus.nexus_server.warehouse.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    private final ComplaintService service;
    public ComplaintController(ComplaintService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    public ComplaintResponse create(@Valid @RequestBody CreateComplaintRequest request,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.create(request, user);
    }
}
