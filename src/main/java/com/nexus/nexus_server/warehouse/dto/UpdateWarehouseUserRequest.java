package com.nexus.nexus_server.warehouse.dto;

import java.util.UUID;

public record UpdateWarehouseUserRequest(
        String fullName,
        String email,
        String contactNumber,
        UUID warehouseId
) {}