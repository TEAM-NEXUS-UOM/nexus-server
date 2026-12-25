
package com.nexus.nexus_server.auth.dto;

public record CreateAdminUserRequest(
        String fullName,
        String email,
        String contactNumber,
        String nic,
        String password
) {
}

