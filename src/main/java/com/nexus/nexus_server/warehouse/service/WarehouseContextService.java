package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Answers "which warehouse does the logged-in admin or supervisor work at?". */
@Service
public class WarehouseContextService {

    private final WarehouseAdminRepository warehouseAdminRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;

    public WarehouseContextService(
            WarehouseAdminRepository warehouseAdminRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository
    ) {
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
    }

    public UUID getWarehouseId(CustomUserDetails user) {
        return warehouseAdminRepository.findById(user.getUserId())
                .map(WarehouseAdmin::getWarehouseId)
                .or(() -> warehouseSupervisorRepository.findById(user.getUserId())
                        .map(WarehouseSupervisor::getWarehouseId))
                .orElseThrow(() -> new AccessDeniedException("No warehouse assignment found for this user"));
    }
}
