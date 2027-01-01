
package com.nexus.nexus_server.auth.dto;

public record UpdateAdminUserRequest(
        String fullName,
        String email,
        String contactNumber
) {
}
