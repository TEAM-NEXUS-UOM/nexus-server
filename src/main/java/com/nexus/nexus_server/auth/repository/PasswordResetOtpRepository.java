package com.nexus.nexus_server.auth.repository;

import com.nexus.nexus_server.auth.entity.PasswordResetOtp;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetOtpRepository
        extends JpaRepository<PasswordResetOtp, UUID> {

    // Find and lock the latest active, unverified OTP.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetOtp>
    findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
            UUID userId,
            OffsetDateTime now
    );

    // Count all OTP requests made by this user within the time window.
    long countByUser_UserIdAndCreatedAtAfter(
            UUID userId,
            OffsetDateTime since
    );

    // Invalidate all previous unused OTPs for this user.
    @Modifying
    @Query("""
            UPDATE PasswordResetOtp otp
            SET otp.usedAt = CURRENT_TIMESTAMP
            WHERE otp.user.userId = :userId
              AND otp.usedAt IS NULL
            """)
    int invalidateUnusedOtps(
            @Param("userId") UUID userId
    );

    // Find and lock the latest valid reset token.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetOtp>
    findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNotNullAndResetTokenHashIsNotNullAndResetTokenExpiresAtAfterOrderByCreatedAtDesc(
            UUID userId,
            OffsetDateTime now
    );
}
