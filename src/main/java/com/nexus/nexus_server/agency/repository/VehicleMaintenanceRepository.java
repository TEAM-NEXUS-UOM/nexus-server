package com.nexus.nexus_server.agency.repository;

import com.nexus.nexus_server.agency.entity.VehicleMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface VehicleMaintenanceRepository extends JpaRepository <VehicleMaintenance, UUID> {

    List<VehicleMaintenance> findByVehicleIdOrderByServiceDateDesc(UUID vehicleId);
}
