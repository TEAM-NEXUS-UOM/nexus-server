package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.common.enums.Role;

import java.util.UUID;

public record CreateWarehouseUserRequest(
        String fullName,
        String email,
        String contactNumber,
        String nic,
        String password,
        Role role,
        UUID warehouseId
) {}