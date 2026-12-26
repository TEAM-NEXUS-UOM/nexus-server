package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AgencyOrderRepository extends JpaRepository<AgencyOrder, UUID> {

    // Newest first; status is stored as text (see AgencyOrderStatus)
    List<AgencyOrder> findByStatusOrderByCreatedAtDesc(String status);

    List<AgencyOrder> findAllByOrderByCreatedAtDesc();
}