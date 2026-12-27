package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StockAdjustmentRequest(

        @NotNull
        UUID productId,

        @NotNull
        @Min(0)
        Integer newQuantityOnHand,

        @Size(max = 500)
        String note

) {
}