package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.ReturnItemCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record OutletReturnItemRequest(
    @NotNull UUID productId,
    @NotNull @Positive Integer quantity,
    @NotNull ReturnItemCondition itemCondition
) {}
