
package com.nexus.nexus_server.auth.controller;

import com.nexus.nexus_server.auth.dto.ChangePasswordRequest;
import com.nexus.nexus_server.auth.dto.ChangePasswordResponse;
import com.nexus.nexus_server.auth.dto.CurrentUserResponse;
import com.nexus.nexus_server.auth.dto.ForgotPasswordRequest;
import com.nexus.nexus_server.auth.dto.LoginRequest;
import com.nexus.nexus_server.auth.dto.LoginResponse;
import com.nexus.nexus_server.auth.dto.PasswordResetResponse;
import com.nexus.nexus_server.auth.dto.ResetPasswordRequest;
import com.nexus.nexus_server.auth.dto.VerifyOtpRequest;
import com.nexus.nexus_server.auth.service.AuthService;
import com.nexus.nexus_server.auth.service.PasswordResetService;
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
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService
    ) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    // User login.
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    // Get the currently authenticated user's safe profile.
    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        CurrentUserResponse response =
                CurrentUserResponse.from(userDetails.getUser());

        return ResponseEntity.ok(response);
    }

    // Change the currently authenticated user's password.
    @PatchMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        ChangePasswordResponse response =
                authService.changePassword(userDetails.getUserId(), request);

        return ResponseEntity.ok(response);
    }

    // Request a password reset OTP.
    @PostMapping("/forgot-password")
    public ResponseEntity<PasswordResetResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        return ResponseEntity.ok(
                passwordResetService.forgotPassword(request)
        );
    }

    // Verify the password reset OTP.
    @PostMapping("/verify-otp")
    public ResponseEntity<PasswordResetResponse> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request
    ) {
        return ResponseEntity.ok(
                passwordResetService.verifyOtp(request)
        );
    }

    // Reset password using the verified reset token.
    @PostMapping("/reset-password")
    public ResponseEntity<PasswordResetResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        return ResponseEntity.ok(
                passwordResetService.resetPassword(request)
        );
    }
}
