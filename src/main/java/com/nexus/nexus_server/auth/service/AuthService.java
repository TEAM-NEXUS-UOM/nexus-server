
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.security.JwtService;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AgencyManagerRepository agencyManagerRepository;
    private final WarehouseAdminRepository warehouseAdminRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AgencyManagerRepository agencyManagerRepository,
            WarehouseAdminRepository warehouseAdminRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.agencyManagerRepository = agencyManagerRepository;
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                request.getPassword()
                        )
                );

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails);
        UUID userId = userDetails.getUserId();

        return new LoginResponse(
                "Login successful",
                token,
                "Bearer",
                userId,
                userDetails.getFullName(),
                userDetails.getUsername(),
                userDetails.getUser().getRole().name(),
                findAgencyId(userId),
                findWarehouseId(userId)
        );
    }

    /** The agency an agency manager works for, or null for any other user. */
    private UUID findAgencyId(UUID userId) {
        return agencyManagerRepository.findById(userId)
                .map(AgencyManager::getAgencyId)
                .orElse(null);
    }

    /** The warehouse a warehouse admin or supervisor works at, or null for any other user. */
    private UUID findWarehouseId(UUID userId) {
        return warehouseAdminRepository.findById(userId)
                .map(WarehouseAdmin::getWarehouseId)
                .or(() -> warehouseSupervisorRepository.findById(userId)
                        .map(WarehouseSupervisor::getWarehouseId))
                .orElse(null);
    }
}
