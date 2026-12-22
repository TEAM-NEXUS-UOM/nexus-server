package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface WarehouseHandoverItemRepository extends JpaRepository<WarehouseHandoverItem, UUID> {

    List<WarehouseHandoverItem> findByWarehouseHandover_HandoverIdIn(Collection<UUID> handoverIds);
}
