package com.nexus.nexus_server.agency.dto;

import java.time.LocalDate;
import java.util.UUID;

public record DriverResponse(
        UUID driverId,
        UUID agencyId,
        String fullName,
        String nic,
        String contactNumber,
        String address,
        String licenceNumber,
        LocalDate licenceExpiryDate,
        boolean active
) {
}
