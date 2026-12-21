package com.nexus.nexus_server.agency.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Body of POST /api/agency/drivers. */
public record CreateDriverRequest(

        @NotBlank(message = "fullName is required")
        @Size(max = 150, message = "fullName can be at most 150 characters")
        String fullName,

        @NotBlank(message = "nic is required")
        @Pattern(regexp = ValidationPatterns.NIC, message = "nic must be 9 digits + V/X or 12 digits")
        String nic,

        @NotBlank(message = "contactNumber is required")
        @Pattern(regexp = ValidationPatterns.PHONE, message = "contactNumber must be 9 to 15 digits")
        String contactNumber,

        // Optional
        String address,

        @NotBlank(message = "licenceNumber is required")
        @Size(max = 20, message = "licenceNumber can be at most 20 characters")
        String licenceNumber,

        @NotNull(message = "licenceExpiryDate is required")
        @Future(message = "licence must not be expired")
        LocalDate licenceExpiryDate
) {
}
