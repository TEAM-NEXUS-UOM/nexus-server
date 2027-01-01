
package com.nexus.nexus_server.agency.dto;

import java.util.UUID;

public record UpdateAgencyManagerRequest(
        String fullName,
        String email,
        String contactNumber,
        UUID agencyId
) {
}
