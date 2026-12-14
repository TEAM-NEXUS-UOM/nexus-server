package com.nexus.nexus_server.common.dto;

import java.time.OffsetDateTime;

public record ApiErrorResponse(

        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {}
