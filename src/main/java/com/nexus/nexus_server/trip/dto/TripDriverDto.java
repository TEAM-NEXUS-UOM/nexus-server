package com.nexus.nexus_server.trip.dto;

import java.util.UUID;

public record TripDriverDto(
        UUID driverId,
        String fullName,
        String contactNumber,
        String licenceNumber
) {
}
