
package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AgentRepository extends JpaRepository<Agent, UUID> {
}
