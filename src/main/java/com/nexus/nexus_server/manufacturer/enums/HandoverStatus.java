package com.nexus.nexus_server.manufacturer.enums;

/**
 * Status of a warehouse handover. Values must match ck_warehouse_handover_status.
 * WarehouseHandover.status is stored as text, so use {@code name()} when setting it.
 */
public enum HandoverStatus {
    DRAFT,
    SENT,
    RECEIVED,
    REJECTED
}
