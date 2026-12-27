
package com.nexus.nexus_server.manufacturer.repository;

import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ManufacturerInventoryRepository
        extends JpaRepository<ManufacturerInventory, UUID> {

    Optional<ManufacturerInventory> findByProduct_ProductId(UUID productId);

    boolean existsByProduct_ProductId(UUID productId);

    List<ManufacturerInventory> findAllByProduct_ProductIdIn(
            Collection<UUID> productIds
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT inventory
            FROM ManufacturerInventory inventory
            WHERE inventory.product.productId = :productId
            """)
    Optional<ManufacturerInventory> findByProductIdForUpdate(
            @Param("productId") UUID productId
    );
}
