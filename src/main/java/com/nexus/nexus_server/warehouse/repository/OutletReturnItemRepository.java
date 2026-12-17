package com.nexus.nexus_server.warehouse.repository;

import com.nexus.nexus_server.warehouse.entity.OutletReturnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface OutletReturnItemRepository extends JpaRepository<OutletReturnItem, UUID> {
    List<OutletReturnItem> findByReturnId(UUID returnId);
}
