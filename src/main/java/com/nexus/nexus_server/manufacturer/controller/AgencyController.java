
package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.manufacturer.service.AgencyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/agencies")
public class AgencyController {

    private final AgencyService agencyService;

    public AgencyController(AgencyService agencyService) {
        this.agencyService = agencyService;
    }

    // View all agencies
    @GetMapping
    public List<Agency> getAllAgencies() {
        return agencyService.getAllAgencies();
    }

    // View agency by ID
    @GetMapping("/{agencyId}")
    public Agency getAgencyById(@PathVariable UUID agencyId) {
        return agencyService.getAgencyById(agencyId);
    }

    // View all active agencies
    @GetMapping("/active")
    public List<Agency> getAllActiveAgencies() {
        return agencyService.getActiveAgencies();
    }

    // Create a new agency
    @PostMapping
    public Agency addNewAgency(@RequestBody Agency agency) {
        return agencyService.createAgency(agency);
    }
}
