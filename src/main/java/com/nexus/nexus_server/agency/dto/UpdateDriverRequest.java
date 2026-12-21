package com.nexus.nexus_server.agency.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Body of PATCH /api/agency/drivers/{id}. Every field is optional:
 * only the fields that are sent are changed. NIC cannot be changed.
 */
public record UpdateDriverRequest(

        @Size(max = 150, message = "fullName can be at most 150 characters")
        String fullName,

        @Pattern(regexp = ValidationPatterns.PHONE, message = "contactNumber must be 9 to 15 digits")
        String contactNumber,

        String address,

        @Size(max = 20, message = "licenceNumber can be at most 20 characters")
        String licenceNumber,

        LocalDate licenceExpiryDate,

        // false = deactivate the driver (kept for history, not deleted)
        Boolean active
) {
}
