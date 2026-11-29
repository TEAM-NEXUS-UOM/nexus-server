
package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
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

        return new LoginResponse(
                "Login successful",
                token,
                "Bearer",
                userDetails.getUserId(),
                userDetails.getFullName(),
                userDetails.getUsername(),
                userDetails.getUser().getRole().name()
        );
    }
}
