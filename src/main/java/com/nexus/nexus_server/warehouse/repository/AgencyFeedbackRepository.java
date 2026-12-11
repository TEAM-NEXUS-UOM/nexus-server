package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.AgencyFeedback;
import java.util.UUID;

public interface AgencyFeedbackRepository extends JpaRepository<AgencyFeedback, UUID> {
    java.util.List<AgencyFeedback> findByAgencyIdOrderByCreatedAtDesc(UUID agencyId);
}
