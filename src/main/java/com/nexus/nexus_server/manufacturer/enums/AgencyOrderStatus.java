package com.nexus.nexus_server.manufacturer.enums;

/**
 * Status of an agency order. Values must match ck_agency_order_status.
 * AgencyOrder.status is stored as text, so use {@code name()} when setting it.
 */
public enum AgencyOrderStatus {
    DRAFT,
    CONFIRMED,
    HANDED_OVER,
    DISPATCHED,
    CANCELLED
}
