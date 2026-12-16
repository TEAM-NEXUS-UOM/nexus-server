package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateOutletReturnRequest;
import com.nexus.nexus_server.warehouse.dto.OutletReturnResponse;
import com.nexus.nexus_server.warehouse.service.OutletReturnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/outlet-returns")
public class OutletReturnController {
    private final OutletReturnService service;
    public OutletReturnController(OutletReturnService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENT')")
    public OutletReturnResponse create(@Valid @RequestBody CreateOutletReturnRequest request,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.create(request, user);
    }
}
