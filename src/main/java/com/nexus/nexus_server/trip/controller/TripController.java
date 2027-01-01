package com.nexus.nexus_server.trip.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.CompletedTripSummaryResponse;
import com.nexus.nexus_server.trip.dto.CreateTripRequest;
import com.nexus.nexus_server.trip.dto.DeliveryIssueResponse;
import com.nexus.nexus_server.trip.dto.ReportDeliveryIssueRequest;
import com.nexus.nexus_server.trip.dto.TripDetailResponse;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopDetailResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.dto.UpdateTripStatusRequest;
import com.nexus.nexus_server.trip.dto.UpdateTripStopStatusRequest;
import com.nexus.nexus_server.trip.service.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

    @GetMapping("/completed")
    @PreAuthorize("hasAnyRole('AGENCY_MANAGER','AGENT')")
    @Operation(operationId = "getCompletedTrips", summary = "Completed trips (tripId and tripDate) for the agent or the agency manager")
    public List<CompletedTripSummaryResponse> getCompletedTrips(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return tripService.getCompletedTrips(userDetails);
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
    @Operation(operationId = "getTrip", summary = "One trip with its driver, vehicle, shops and items")
    public ResponseEntity<TripDetailResponse> getTrip(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TripDetailResponse response = tripService.getTrip(tripId, userDetails);
        return ResponseEntity.ok(response);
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

    @PatchMapping("/{tripId}/status")
    public ResponseEntity<TripResponse> updateTripStatus(
            @PathVariable UUID tripId,
            @Valid @RequestBody UpdateTripStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TripResponse response = tripService.updateTripStatus(tripId, request, userDetails);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stops/skipped")
    public ResponseEntity<List<TripStopDetailResponse>> getAllSkippedStops(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<TripStopDetailResponse> response = tripService.getAllSkippedStops(userDetails);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{tripId}/stops/skipped")
    public ResponseEntity<List<TripStopDetailResponse>> getSkippedStopsByTripId(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<TripStopDetailResponse> response = tripService.getSkippedStopsByTripId(tripId, userDetails);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{tripId}/stops/{stopId}/status")
    public ResponseEntity<TripStopResponse> updateTripStopStatus(
            @PathVariable UUID tripId,
            @PathVariable UUID stopId,
            @Valid @RequestBody UpdateTripStopStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TripStopResponse response = tripService.updateTripStopStatus(tripId, stopId, request, userDetails);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{tripId}/issues")
    public ResponseEntity<DeliveryIssueResponse> reportTripIssue(
            @PathVariable UUID tripId,
            @Valid @RequestBody ReportDeliveryIssueRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        DeliveryIssueResponse response = tripService.reportTripIssue(tripId, request, userDetails);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{tripId}/issues")
    public ResponseEntity<List<DeliveryIssueResponse>> getTripIssues(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<DeliveryIssueResponse> response = tripService.getTripIssues(tripId, userDetails);
        return ResponseEntity.ok(response);
    }
}
