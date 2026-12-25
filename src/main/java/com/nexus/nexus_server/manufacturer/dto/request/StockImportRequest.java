package com.nexus.nexus_server.manufacturer.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record StockImportRequest(

        @NotEmpty
        @Valid
        List<StockImportItemRequest> items,

        @Size(max = 255)
        String fileName,

        @Size(max = 500)
        String note

) {
}