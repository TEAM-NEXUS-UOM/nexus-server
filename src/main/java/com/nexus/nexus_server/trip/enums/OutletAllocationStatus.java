package com.nexus.nexus_server.trip.enums;

/**
 * Status of the goods planned for one shop.
 * Values must match ck_outlet_allocation_status in V5_2__create_outlet_allocation.sql.
 */
public enum OutletAllocationStatus {
    DRAFT,
    CONFIRMED,
    LOADED,
    DELIVERED,
    PARTIALLY_DELIVERED,
    FAILED,
    CANCELLED
}
