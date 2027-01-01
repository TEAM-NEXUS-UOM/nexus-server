package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;

import java.util.List;
import java.util.UUID;

/** A received handover, with the dispatch schedule and the allocations (one per agency order) made from it. */
public record HandoverReceivedResponse(
        HandoverResponse handover,
        UUID scheduleId,
        List<UUID> allocationIds
) {
}
