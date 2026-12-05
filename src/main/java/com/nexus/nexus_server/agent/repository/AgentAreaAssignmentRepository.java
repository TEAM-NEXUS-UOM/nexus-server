package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.AgentAreaAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgentAreaAssignmentRepository extends JpaRepository<AgentAreaAssignment, UUID> {
    List<AgentAreaAssignment> findByAgentIdAndAssignedToIsNull(UUID agentId);   // active areas of an agent
    List<AgentAreaAssignment> findByAreaIdAndAssignedToIsNull(UUID areaId);     // active agents of an area
}