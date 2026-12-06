package com.nexus.nexus_server.agent.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "agent_area_assignment")
@Getter
@Setter
public class AgentAreaAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Column(name = "area_id", nullable = false)
    private UUID areaId;

    @Column(name = "assigned_by", nullable = false)
    private UUID assignedBy;

    @Column(name = "assigned_from", nullable = false, insertable = false, updatable = false)
    private LocalDate assignedFrom;

    @Column(name = "assigned_to")
    private LocalDate assignedTo;
}