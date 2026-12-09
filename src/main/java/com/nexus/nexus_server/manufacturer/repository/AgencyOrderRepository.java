package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AgencyOrderRepository extends JpaRepository<AgencyOrder, UUID> {
}