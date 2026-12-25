package com.nexus.nexus_server.manufacturer.repository;
import jakarta.persistence.LockModeType;
import org.hibernate.internal.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgencyOrderRepository extends JpaRepository<AgencyOrder, UUID> {

    List<AgencyOrder> findByStatusOrderByCreatedAtDesc(String status);

    List<AgencyOrder> findAllByOrderByCreatedAtDesc();

    List<AgencyOrder> findBySapReport_ReportId(UUID reportId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT order
        FROM AgencyOrder order
        WHERE order.orderId = :orderId
        """)
    Optional<AgencyOrder> findByIdForUpdate(
            @Param("orderId") UUID orderId
    );
}