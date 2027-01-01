package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.NotBlank;
public record WarehouseIssueRequest(@NotBlank String description) {}
