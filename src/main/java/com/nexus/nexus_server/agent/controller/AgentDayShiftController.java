package com.nexus.nexus_server.agent.controller;

import com.nexus.nexus_server.agent.dto.AgentDayShiftResponse;
import com.nexus.nexus_server.agent.dto.ShiftCheckInRequest;
import com.nexus.nexus_server.agent.dto.ShiftCheckOutRequest;
import com.nexus.nexus_server.agent.service.AgentDayShiftService;
import com.nexus.nexus_server.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent/shifts")
public class AgentDayShiftController {

    private final AgentDayShiftService agentDayShiftService;

    public AgentDayShiftController(AgentDayShiftService agentDayShiftService) {
        this.agentDayShiftService = agentDayShiftService;
    }

    @PostMapping("/check-in")
    public ResponseEntity<AgentDayShiftResponse> checkIn(
            @Valid @RequestBody(required = false) ShiftCheckInRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        AgentDayShiftResponse response = agentDayShiftService.checkIn(request, userDetails);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/check-out")
    public ResponseEntity<AgentDayShiftResponse> checkOut(
            @Valid @RequestBody(required = false) ShiftCheckOutRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        AgentDayShiftResponse response = agentDayShiftService.checkOut(request, userDetails);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/today")
    public ResponseEntity<AgentDayShiftResponse> getTodayShift(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(agentDayShiftService.getTodayShift(userDetails));
    }
}
