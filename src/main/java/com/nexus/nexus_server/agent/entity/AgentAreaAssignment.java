package com.nexus.nexus_server.agent.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "agent_area_assignment")
public class AgentAreaAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "assignment_id")
    private UUID assignmentId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;               // agent.user_id (Sajan's table): plain UUID

    @Column(name = "area_id", nullable = false)
    private UUID areaId;                // your own table, plain UUID is fine

    @Column(name = "assigned_by", nullable = false)
    private UUID assignedBy;            // agency_manager.user_id (Sajan's table): plain UUID

    @Column(name = "assigned_from", insertable = false, updatable = false)
    private LocalDate assignedFrom;     // DB default CURRENT_DATE

    @Column(name = "assigned_to")
    private LocalDate assignedTo;       // null = assignment is still active

    // getters and setters
}