package com.nexus.nexus_server.agent.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AgentDayShiftResponse(
        UUID shiftId,
        UUID agentId,
        LocalDate shiftDate,
        OffsetDateTime checkInAt,
        OffsetDateTime checkOutAt,
        BigDecimal checkInLat,
        BigDecimal checkInLng,
        BigDecimal checkOutLat,
        BigDecimal checkOutLng
) {
}

