package com.nexus.nexus_server.trip.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.CreateTripRequest;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.service.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trips")
@Tag(name = "Delivery trips", description = "Agency trips from the agency to the shops")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping("/today")
    @Operation(operationId = "getTodayTrips", summary = "Today's trips for the agent or the agency manager")
    public List<TripResponse> getTodayTrips(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return tripService.getTodayTrips(userDetails);
    }

    @GetMapping
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    @Operation(operationId = "listTrips", summary = "The agency's trips for a date (?date=YYYY-MM-DD), or all")
    public List<TripResponse> listTrips(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return tripService.listTrips(date, user);
    }

    @GetMapping("/{tripId}")
    @PreAuthorize("hasAnyRole('AGENCY_MANAGER','AGENT')")
    @Operation(operationId = "getTrip", summary = "One trip with its stops and items")
    public TripResponse getTrip(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return tripService.getTrip(tripId, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENCY_MANAGER')")
    @Operation(operationId = "createTrip", summary = "Create a delivery trip: agent, vehicle, driver and shops")
    public TripResponse createTrip(
            @Valid @RequestBody CreateTripRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return tripService.createTrip(request, user);
    }
}
