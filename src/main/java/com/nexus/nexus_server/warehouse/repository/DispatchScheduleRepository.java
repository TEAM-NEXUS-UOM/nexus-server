package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import java.util.UUID;
import java.time.LocalDate;

public interface DispatchScheduleRepository extends JpaRepository<DispatchSchedule, UUID> {
    java.util.List<DispatchSchedule> findByWarehouseIdAndScheduledDate(UUID warehouseId, LocalDate scheduledDate);
    java.util.List<DispatchSchedule> findByWarehouseIdOrderByScheduledDateDesc(
        UUID warehouseId);

    java.util.List<DispatchSchedule> findByWarehouseIdAndScheduledDateOrderByScheduledDateDesc(
        UUID warehouseId, LocalDate scheduledDate);
}
