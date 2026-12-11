package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.Complaint;
import java.util.UUID;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {
    java.util.List<Complaint> findByAgencyIdAndStatusOrderByCreatedAtDesc(UUID agencyId, String status);
}
