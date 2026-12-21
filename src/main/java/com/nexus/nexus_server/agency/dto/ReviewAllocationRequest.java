package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.agency.enums.ReviewOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/agency/allocations/{id}/review. */
public record ReviewAllocationRequest(

        @NotNull(message = "outcome is required")
        ReviewOutcome outcome,

        // Required when the outcome is REJECTED or CHANGE_REQUESTED
        @Size(max = 1000, message = "comments can be at most 1000 characters")
        String comments
) {
}
