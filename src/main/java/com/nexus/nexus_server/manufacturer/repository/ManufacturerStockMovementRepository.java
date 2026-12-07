package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ManufacturerStockMovementRepository extends JpaRepository<ManufacturerStockMovement, UUID> {
}