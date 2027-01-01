package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
public record WarehousePreparationRequest(@NotNull Boolean vehicleArrived, @NotBlank String parkingArea,
                                          @NotNull List<String> checks) {}
