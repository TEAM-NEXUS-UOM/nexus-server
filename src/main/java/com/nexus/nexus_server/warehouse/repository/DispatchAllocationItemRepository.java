package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import java.util.UUID;

public interface DispatchAllocationItemRepository extends JpaRepository<DispatchAllocationItem, UUID> {
    java.util.List<DispatchAllocationItem> findByDispatchAllocationId(UUID dispatchAllocationId);

    java.util.List<DispatchAllocationItem> findByDispatchAllocationIdIn(java.util.Collection<UUID> dispatchAllocationIds);
}
