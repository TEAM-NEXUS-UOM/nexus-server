package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface WarehouseHandoverItemRepository extends JpaRepository<WarehouseHandoverItem, UUID> {
}