package com.nexus.nexus_server.agent.repository;

import com.nexus.nexus_server.agent.entity.AgentDayShift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface AgentDayShiftRepository extends JpaRepository<AgentDayShift, UUID> {

    Optional<AgentDayShift> findByAgentIdAndShiftDate(UUID agentId, LocalDate shiftDate);

    boolean existsByAgentIdAndShiftDate(UUID agentId, LocalDate shiftDate);
}
