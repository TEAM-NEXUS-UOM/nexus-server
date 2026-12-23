package com.nexus.nexus_server.trip.controller;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.DeliveryIssueResponse;
import com.nexus.nexus_server.trip.dto.ReportDeliveryIssueRequest;
import com.nexus.nexus_server.trip.dto.TripDetailResponse;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopDetailResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.dto.UpdateTripStatusRequest;
import com.nexus.nexus_server.trip.dto.UpdateTripStopStatusRequest;
import com.nexus.nexus_server.trip.service.TripService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trips")

public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping("/today")
    public ResponseEntity<List<TripResponse>> getTodayTrips(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(tripService.getTodayTrips(userDetails));
    }

    @GetMapping("/{tripId}")
    public ResponseEntity<TripDetailResponse> getTripById(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(tripService.getTripById(tripId, userDetails));
    }

    @PatchMapping("/{tripId}/status")
    public ResponseEntity<TripResponse> updateTripStatus(
            @PathVariable UUID tripId,
            @Valid @RequestBody UpdateTripStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                tripService.updateTripStatus(tripId, request, userDetails));
    }

    @GetMapping("/stops/skipped")
    public ResponseEntity<List<TripStopDetailResponse>> getAllSkippedStops(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(tripService.getAllSkippedStops(userDetails));
    }

    @GetMapping("/{tripId}/stops/skipped")
    public ResponseEntity<List<TripStopDetailResponse>> getSkippedStopsByTripId(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(tripService.getSkippedStopsByTripId(tripId, userDetails));
    }

    @PatchMapping("/{tripId}/stops/{stopId}/status")
    public ResponseEntity<TripStopResponse> updateTripStopStatus(
            @PathVariable UUID tripId,
            @PathVariable UUID stopId,
            @Valid @RequestBody UpdateTripStopStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                tripService.updateTripStopStatus(tripId, stopId, request, userDetails));
    }

    @PostMapping("/{tripId}/issues")
    public ResponseEntity<DeliveryIssueResponse> reportTripIssue(
            @PathVariable UUID tripId,
            @Valid @RequestBody ReportDeliveryIssueRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tripService.reportTripIssue(tripId, request, userDetails));
    }
    @GetMapping("/{tripId}/issues")
    public ResponseEntity<List<DeliveryIssueResponse>> getTripIssues(
            @PathVariable UUID tripId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(tripService.getTripIssues(tripId, userDetails));
    }


}
