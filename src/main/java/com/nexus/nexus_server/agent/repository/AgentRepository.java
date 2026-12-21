package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.Agent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgentRepository extends JpaRepository<Agent, UUID> {

    // Loads each agent's user row in the same query (name, phone, status), avoiding one query per agent
    @EntityGraph(attributePaths = "user")
    List<Agent> findByAgencyId(UUID agencyId);
}
