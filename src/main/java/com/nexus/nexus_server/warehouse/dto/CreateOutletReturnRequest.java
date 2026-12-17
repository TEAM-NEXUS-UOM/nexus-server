package com.nexus.nexus_server.warehouse.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record CreateOutletReturnRequest(
    @NotNull UUID outletId,
    @NotBlank @Size(max = 4000) String reason,
    @NotEmpty List<@Valid OutletReturnItemRequest> items
) {}
