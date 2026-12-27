package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ManufacturerStockMovementRepository
        extends JpaRepository<ManufacturerStockMovement, UUID> {

    List<ManufacturerStockMovement> findAllByOrderByCreatedAtDesc();

    List<ManufacturerStockMovement>
    findByInventory_Product_ProductIdOrderByCreatedAtDesc(UUID productId);

    List<ManufacturerStockMovement>
    findByReferenceTypeAndReferenceIdOrderByCreatedAtDesc(
            String referenceType,
            UUID referenceId
    );
}