package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.DispatchScheduleStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DispatchScheduleResponse(
    UUID scheduleId, UUID handoverId, UUID warehouseId, LocalDate scheduledDate,
    UUID createdBy, UUID supervisorId, DispatchScheduleStatus status,
    OffsetDateTime createdAt, OffsetDateTime updatedAt
) {}
