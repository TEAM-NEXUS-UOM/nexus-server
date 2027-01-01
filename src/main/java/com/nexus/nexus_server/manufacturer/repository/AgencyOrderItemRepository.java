package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgencyOrderItemRepository
        extends JpaRepository<AgencyOrderItem, UUID> {

    List<AgencyOrderItem> findByAgencyOrder_OrderIdIn(
            Collection<UUID> orderIds
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT item
            FROM AgencyOrderItem item
            JOIN FETCH item.agencyOrder
            JOIN FETCH item.product
            WHERE item.orderItemId = :itemId
            """)
    Optional<AgencyOrderItem> findByIdForUpdate(
            @Param("itemId") UUID itemId
    );

    /**
     * Locks every product line belonging to the selected report orders.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT item
            FROM AgencyOrderItem item
            JOIN FETCH item.agencyOrder
            JOIN FETCH item.product
            WHERE item.agencyOrder.orderId IN :orderIds
            ORDER BY item.orderItemId
            """)
    List<AgencyOrderItem> findByOrderIdsForUpdate(
            @Param("orderIds") Collection<UUID> orderIds
    );
}