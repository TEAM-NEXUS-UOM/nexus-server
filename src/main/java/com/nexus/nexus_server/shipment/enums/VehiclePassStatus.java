package com.nexus.nexus_server.shipment.enums;
/**
Status of a vehicle pass.
Values must match ck_vehicle_pass_status.
REQUESTED -> ISSUED (Warehouse Admin)
ISSUED -> USED (Warehouse Supervisor at the gate)
CANCELLED and REJECTED require a reason.
*/
public enum VehiclePassStatus {
REQUESTED,
ISSUED,
USED,
CANCELLED,
REJECTED
}