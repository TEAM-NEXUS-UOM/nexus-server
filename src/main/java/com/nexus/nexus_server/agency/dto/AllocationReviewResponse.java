package com.nexus.nexus_server.agency.dto;

import com.nexus.nexus_server.agency.enums.ReviewOutcome;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/** The saved review and the allocation status after it. */
public record AllocationReviewResponse(
        UUID reviewId,
        UUID dispatchAllocationId,
        ReviewOutcome outcome,
        String comments,
        OffsetDateTime reviewedAt,
        DispatchAllocationStatus allocationStatus
) {
}
