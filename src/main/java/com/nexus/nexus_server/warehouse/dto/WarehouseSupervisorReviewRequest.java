package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
public record WarehouseSupervisorReviewRequest(@NotEmpty List<String> checks) {}
