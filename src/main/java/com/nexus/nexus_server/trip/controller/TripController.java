package com.nexus.nexus_server.trip.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.CreateTripRequest;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.service.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
