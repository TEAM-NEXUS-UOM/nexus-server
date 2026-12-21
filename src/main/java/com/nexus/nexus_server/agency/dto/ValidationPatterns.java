package com.nexus.nexus_server.agency.dto;

/** Input formats shared by the agency DTOs, kept in one place. */
public final class ValidationPatterns {

    /** Sri Lankan NIC: old format 9 digits + V/X, or new format 12 digits (same as ck_driver_nic). */
    public static final String NIC = "^([0-9]{9}[VvXx]|[0-9]{12})$";

    /** Phone number: optional +, then 9 to 15 digits. */
    public static final String PHONE = "^\\+?[0-9]{9,15}$";

    private ValidationPatterns() {
        // Constants only
    }
}
