
package com.nexus.nexus_server.agency.dto;

import java.math.BigDecimal;

public record CreateAgencyRequest(
        String agencyCode,
        String agencyName,
        String email,
        String contactNumber,
        String address,
        BigDecimal latitude,
        BigDecimal longitude
) {}
