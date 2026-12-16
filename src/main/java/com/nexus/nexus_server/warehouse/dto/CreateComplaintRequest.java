package com.nexus.nexus_server.warehouse.dto;

import com.nexus.nexus_server.warehouse.enums.ComplaintType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateComplaintRequest(
    UUID outletId,
    UUID tripId,
    @NotNull ComplaintType complaintType,
    @NotBlank @Size(max = 5000) String description
) {}
