package com.nexus.nexus_server.warehouse.dto;
import jakarta.validation.constraints.Size;
public record PickupConfirmationRequest(@Size(max=2000) String signatureUrl, @Size(max=4000) String remarks) {}
