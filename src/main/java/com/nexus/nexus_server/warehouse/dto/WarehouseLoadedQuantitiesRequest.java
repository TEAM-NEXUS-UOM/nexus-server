package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;
public record WarehouseLoadedQuantitiesRequest(@NotNull Map<UUID, Integer> quantities) {}
