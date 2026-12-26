package com.nexus.nexus_server.trip.dto;

import com.nexus.nexus_server.trip.enums.DeliveryIssueType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ReportDeliveryIssueRequest(
        @NotNull(message = "issueType is required")
        DeliveryIssueType issueType,
        @NotBlank(message = "description is required")
        String description,
        UUID tripStopId,
        UUID reviewedBy,
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        BigDecimal latitude,
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        BigDecimal longitude
) {
}
