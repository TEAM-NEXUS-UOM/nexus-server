package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotNull;
import java.util.List;
public record WarehouseReviewRequest(@NotNull Boolean approved, String reason, List<String> checks) {}
