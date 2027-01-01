package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateMinimumStockRequest(

        @NotNull
        @Min(0)
        Integer minimumStockLevel

) {
}