package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;

import java.time.OffsetDateTime;
import java.util.UUID;

public record WarehouseUserResponse(
        UUID userId,
        String fullName,
        String email,
        String contactNumber,
        String nic,
        Role role,
        AccountStatus accountStatus,
        UUID warehouseId,
        String warehouseName,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime deactivatedAt,
        boolean mustChangePassword
) {}