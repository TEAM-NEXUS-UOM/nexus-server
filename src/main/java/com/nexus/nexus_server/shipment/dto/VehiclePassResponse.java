package com.nexus.nexus_server.shipment.dto;

import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record VehiclePassResponse(
        UUID passId, String passNumber, UUID shipmentTripId, UUID dispatchAllocationId,
        UUID agencyId, UUID vehicleId, String vehicleRegistration, UUID driverId,
        String driverName, String driverContact, UUID agentId, LocalDate validOn,
        VehiclePassStatus status, UUID issuedBy, OffsetDateTime issuedAt,
        UUID verifiedBy, OffsetDateTime verifiedAt, String qrCodeDataUri, String rejectionReason
) {}
