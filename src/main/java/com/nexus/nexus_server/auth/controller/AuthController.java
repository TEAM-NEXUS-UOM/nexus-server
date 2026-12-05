
package com.nexus.nexus_server.auth.controller;

import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.auth.dto.MeResponse;
import com.nexus.nexus_server.auth.service.AuthService;
import com.nexus.nexus_server.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid
            @RequestBody LoginRequest request
    ) {
        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(new MeResponse(
                userDetails.getUserId(),
                userDetails.getFullName(),
                userDetails.getUsername(),
                userDetails.getUser().getRole().name()
        ));
    }
}
