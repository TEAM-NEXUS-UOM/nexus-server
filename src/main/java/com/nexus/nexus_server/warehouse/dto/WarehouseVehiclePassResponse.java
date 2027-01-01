package com.nexus.nexus_server.warehouse.dto;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
public record WarehouseVehiclePassResponse(UUID passId, String passNumber, UUID shipmentTripId,
        UUID dispatchAllocationId, UUID agencyId, String agencyName, UUID vehicleId,
        String vehicleRegistration, UUID driverId, String driverName, String driverContact,
        UUID agentId, LocalDate validOn, VehiclePassStatus status, UUID issuedBy,
        OffsetDateTime issuedAt, UUID verifiedBy, OffsetDateTime verifiedAt,
        String qrToken, String rejectionReason, String qrImage) {
    public WarehouseVehiclePassResponse withQrImage(String image) {
        return new WarehouseVehiclePassResponse(passId, passNumber, shipmentTripId, dispatchAllocationId, agencyId,
                agencyName, vehicleId, vehicleRegistration, driverId, driverName, driverContact, agentId, validOn,
                status, issuedBy, issuedAt, verifiedBy, verifiedAt, qrToken, rejectionReason, image);
    }
}
