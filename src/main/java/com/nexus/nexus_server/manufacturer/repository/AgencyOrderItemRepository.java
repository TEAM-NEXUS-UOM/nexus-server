package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AgencyOrderItemRepository extends JpaRepository<AgencyOrderItem, UUID> {
}