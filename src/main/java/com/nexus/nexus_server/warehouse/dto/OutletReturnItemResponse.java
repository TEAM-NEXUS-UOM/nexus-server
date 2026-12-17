package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.ReturnItemCondition;
import java.util.UUID;

public record OutletReturnItemResponse(
    UUID returnItemId, UUID productId, Integer quantity, ReturnItemCondition itemCondition
) {}
