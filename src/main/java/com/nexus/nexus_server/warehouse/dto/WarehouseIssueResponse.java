package com.nexus.nexus_server.warehouse.dto;
import com.nexus.nexus_server.warehouse.enums.DispatchDiscrepancyType;
import java.time.OffsetDateTime;
import java.util.UUID;
public record WarehouseIssueResponse(UUID discrepancyId, UUID shipmentTripId, UUID reportedBy,
        DispatchDiscrepancyType issueType, Integer quantityAffected, String description,
        String status, OffsetDateTime reportedAt) {}
