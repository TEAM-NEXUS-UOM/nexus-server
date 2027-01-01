package com.nexus.nexus_server.auth.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "password_reset_otp")
public class PasswordResetOtp {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "otp_hash", nullable = false)
    private String otpHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "verified_at")
    private OffsetDateTime verifiedAt;

    @Column(name = "used_at")
    private OffsetDateTime usedAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts = 0;

    @Column(name = "reset_token_hash")
    private String resetTokenHash;

    @Column(name = "reset_token_expires_at")
    private OffsetDateTime resetTokenExpiresAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected PasswordResetOtp() {
    }

    public PasswordResetOtp(
            UUID id,
            AppUser user,
            String otpHash,
            OffsetDateTime expiresAt
    ) {
        this.id = id;
        this.user = user;
        this.otpHash = otpHash;
        this.expiresAt = expiresAt;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public OffsetDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public OffsetDateTime getUsedAt() {
        return usedAt;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public String getResetTokenHash() {
        return resetTokenHash;
    }

    public OffsetDateTime getResetTokenExpiresAt() {
        return resetTokenExpiresAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void incrementFailedAttempts() {
        this.failedAttempts++;
    }

    public void markVerified(
            String resetTokenHash,
            OffsetDateTime expiresAt
    ) {
        this.verifiedAt = OffsetDateTime.now();
        this.resetTokenHash = resetTokenHash;
        this.resetTokenExpiresAt = expiresAt;
    }

    public void markUsed() {
        this.usedAt = OffsetDateTime.now();
    }
}
