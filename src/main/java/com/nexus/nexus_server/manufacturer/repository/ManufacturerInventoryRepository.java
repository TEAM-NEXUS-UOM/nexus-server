package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ManufacturerInventoryRepository extends JpaRepository<ManufacturerInventory, UUID> {
}