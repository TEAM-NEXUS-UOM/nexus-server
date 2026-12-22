package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;

public interface DispatchScheduleRepository extends JpaRepository<DispatchSchedule, UUID> {
    List<DispatchSchedule> findByWarehouseIdAndScheduledDate(UUID warehouseId, LocalDate scheduledDate);

    // Used by WarehouseQueryService.getSchedules (all schedules, newest first)
    List<DispatchSchedule> findByWarehouseIdOrderByScheduledDateDesc(UUID warehouseId);

    // Used by WarehouseQueryService.getSchedules (one date)
    List<DispatchSchedule> findByWarehouseIdAndScheduledDateOrderByScheduledDateDesc(UUID warehouseId, LocalDate scheduledDate);
}
