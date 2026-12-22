package com.nexus.nexus_server.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DispatchScheduleRepository extends JpaRepository<DispatchSchedule, UUID> {

List<DispatchSchedule> findByWarehouseIdAndScheduledDate(
        UUID warehouseId,
        LocalDate scheduledDate
);

// Get all schedules for a warehouse, newest first
List<DispatchSchedule> findByWarehouseIdOrderByScheduledDateDesc(
        UUID warehouseId
);

// Get schedules for a warehouse on a specific date
List<DispatchSchedule> findByWarehouseIdAndScheduledDateOrderByScheduledDateDesc(
        UUID warehouseId,
        LocalDate scheduledDate
);
}