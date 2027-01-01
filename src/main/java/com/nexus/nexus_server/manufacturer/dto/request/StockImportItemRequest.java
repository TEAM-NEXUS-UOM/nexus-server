package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record StockImportItemRequest(

        @NotNull
        UUID productId,

        @NotNull
        @Positive
        Integer quantity

) {
}