package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.ComplaintStatus;
import com.nexus.nexus_server.warehouse.enums.ComplaintType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ComplaintResponse(
    UUID complaintId, UUID agencyId, UUID outletId, UUID tripId, UUID raisedBy,
    ComplaintType complaintType, String description, ComplaintStatus status,
    String resolutionNote, OffsetDateTime createdAt, OffsetDateTime resolvedAt
) {}
