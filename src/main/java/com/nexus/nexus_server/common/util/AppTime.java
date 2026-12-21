package com.nexus.nexus_server.common.util;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Business time zone for the platform. Use this instead of LocalDate.now()
 * so "today" means today in Sri Lanka, whatever time zone the server runs in.
 */
public final class AppTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Colombo");

    private AppTime() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static OffsetDateTime now() {
        return OffsetDateTime.now(ZONE);
    }

    /** The business date (Sri Lanka) of an instant, whatever offset it was sent with. */
    public static LocalDate toBusinessDate(OffsetDateTime dateTime) {
        return dateTime.atZoneSameInstant(ZONE).toLocalDate();
    }
}
