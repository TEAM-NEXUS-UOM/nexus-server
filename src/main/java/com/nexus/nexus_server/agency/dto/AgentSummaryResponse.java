package com.nexus.nexus_server.agency.dto;

import java.util.UUID;

/** An agent of the agency, as shown in the trip planner's agent dropdown. */
public record AgentSummaryResponse(
        UUID agentId,
        String employeeCode,
        String fullName,
        String contactNumber,
        boolean active
) {
}
