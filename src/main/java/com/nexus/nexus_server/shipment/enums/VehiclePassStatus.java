package com.nexus.nexus_server.shipment.enums;

/**
 * Status of a vehicle pass. Values must match ck_vehicle_pass_status.
 * REQUESTED → ISSUED (warehouse admin) → USED (supervisor at the gate); CANCELLED and REJECTED need a reason.
 */
public enum VehiclePassStatus {
    REQUESTED,
    ISSUED,
    USED,
    CANCELLED,
    REJECTED
}
