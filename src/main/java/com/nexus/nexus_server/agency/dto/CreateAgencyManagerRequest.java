
package com.nexus.nexus_server.agency.dto;

import java.util.UUID;

public record CreateAgencyManagerRequest(
        String fullName,
        String email,
        String contactNumber,
        String nic,
        String password,
        UUID agencyId
) {
}
