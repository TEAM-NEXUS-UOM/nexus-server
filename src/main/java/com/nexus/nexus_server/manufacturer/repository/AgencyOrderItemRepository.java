package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AgencyOrderItemRepository extends JpaRepository<AgencyOrderItem, UUID> {

    // "AgencyOrder_OrderId" walks the relation: item.agencyOrder.orderId
    List<AgencyOrderItem> findByAgencyOrder_OrderIdIn(Collection<UUID> orderIds);
}
