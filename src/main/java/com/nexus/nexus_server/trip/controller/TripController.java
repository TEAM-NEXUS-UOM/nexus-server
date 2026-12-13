package com.nexus.nexus_server.trip.controller;


import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.service.TripService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips")

public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping("/today")
    public ResponseEntity<List<TripResponse>> getTodayTrips(
           @AuthenticationPrincipal CustomUserDetails userDetails
    )
    {
        return ResponseEntity.ok(tripService.getTodayTrips(userDetails));
    }


}
