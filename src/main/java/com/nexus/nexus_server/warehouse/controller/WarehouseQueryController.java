package com.nexus.nexus_server.warehouse.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.DispatchScheduleResponse;
import com.nexus.nexus_server.warehouse.dto.WarehouseReportResponse;
import com.nexus.nexus_server.warehouse.service.WarehouseQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
@PreAuthorize("hasAnyRole('WAREHOUSE_ADMIN','WAREHOUSE_SUPERVISOR')")
public class WarehouseQueryController {
    private final WarehouseQueryService service;
    public WarehouseQueryController(WarehouseQueryService service) { this.service = service; }

    @GetMapping("/dispatch-schedules")
    public List<DispatchScheduleResponse> dispatchSchedules(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getSchedules(user, date);
    }

    @GetMapping("/reports")
    public List<WarehouseReportResponse> reports(@AuthenticationPrincipal CustomUserDetails user) {
        return service.getReports(user);
    }
}
