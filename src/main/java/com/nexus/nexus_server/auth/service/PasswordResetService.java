package com.nexus.nexus_server.auth.service;

import com.nexus.nexus_server.auth.dto.ForgotPasswordRequest;
import com.nexus.nexus_server.auth.dto.PasswordResetResponse;
import com.nexus.nexus_server.auth.dto.ResetPasswordRequest;
import com.nexus.nexus_server.auth.dto.VerifyOtpRequest;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.entity.PasswordResetOtp;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.auth.repository.PasswordResetOtpRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class PasswordResetService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetService.class);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final String GENERIC_MESSAGE =
            "If the email address is registered, a password reset OTP will be sent.";

    private final AppUserRepository appUserRepository;
    private final PasswordResetOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    private final int otpExpirationMinutes;
    private final int maxRequestsPerHour;
    private final int maxVerificationAttempts;
    private final int resetTokenExpirationMinutes;
    private final String mailFrom;

    public PasswordResetService(
            AppUserRepository appUserRepository,
            PasswordResetOtpRepository otpRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${app.auth.otp.expiration-minutes:5}")
            int otpExpirationMinutes,
            @Value("${app.auth.otp.max-requests-per-hour:3}")
            int maxRequestsPerHour,
            @Value("${app.auth.otp.max-verification-attempts:5}")
            int maxVerificationAttempts,
            @Value("${app.auth.otp.reset-token-expiration-minutes:10}")
            int resetTokenExpirationMinutes,
            @Value("${app.mail.from}")
            String mailFrom
    ) {
        this.appUserRepository = appUserRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.otpExpirationMinutes = otpExpirationMinutes;
        this.maxRequestsPerHour = maxRequestsPerHour;
        this.maxVerificationAttempts = maxVerificationAttempts;
        this.resetTokenExpirationMinutes = resetTokenExpirationMinutes;
        this.mailFrom = mailFrom;
    }

    // Request a password reset OTP.
    @Transactional
    public PasswordResetResponse forgotPassword(
            ForgotPasswordRequest request
    ) {
        String email = normalizeEmail(request.getEmail());

        // Lock the user row to serialize concurrent OTP requests.
        AppUser user = appUserRepository.findByEmailForUpdate(email)
                .orElse(null);

        // Do not reveal whether an email exists.
        if (user == null) {
            return genericResponse();
        }

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime oneHourAgo = now.minusHours(1);

        long requestCount =
                otpRepository.countByUser_UserIdAndCreatedAtAfter(
                        user.getUserId(),
                        oneHourAgo
                );

        if (requestCount >= maxRequestsPerHour) {
            return genericResponse();
        }

        String otp = String.format(
                Locale.ROOT,
                "%06d",
                SECURE_RANDOM.nextInt(1_000_000)
        );

        // Send email before invalidating the previous OTP.
        // If email delivery fails, the previous OTP remains usable.
        boolean emailSent = sendOtpEmail(
                user.getEmail(),
                user.getFullName(),
                otp
        );

        if (!emailSent) {
            return genericResponse();
        }

        // Invalidate previous unused OTPs for this user.
        otpRepository.invalidateUnusedOtps(user.getUserId());

        PasswordResetOtp passwordResetOtp = new PasswordResetOtp(
                UUID.randomUUID(),
                user,
                passwordEncoder.encode(otp),
                now.plusMinutes(otpExpirationMinutes)
        );

        otpRepository.save(passwordResetOtp);

        return genericResponse();
    }

    // Verify the OTP and issue a short-lived reset token.
    // Keep failed-attempt updates even when an invalid OTP response is returned.
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public PasswordResetResponse verifyOtp(
            VerifyOtpRequest request
    ) {
        String email = normalizeEmail(request.getEmail());

        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(this::invalidOtpException);

        OffsetDateTime now = OffsetDateTime.now();

        PasswordResetOtp otp =
                otpRepository
                        .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                                user.getUserId(),
                                now
                        )
                        .orElseThrow(this::invalidOtpException);

        if (otp.getFailedAttempts() >= maxVerificationAttempts) {
            otp.markUsed();
            otpRepository.save(otp);
            throw invalidOtpException();
        }

        if (!passwordEncoder.matches(
                request.getOtp(),
                otp.getOtpHash()
        )) {
            otp.incrementFailedAttempts();

            if (otp.getFailedAttempts() >= maxVerificationAttempts) {
                otp.markUsed();
            }

            otpRepository.save(otp);

            throw invalidOtpException();
        }

        // Generate a cryptographically secure reset token.
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String resetToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String resetTokenHash = sha256(resetToken);

        otp.markVerified(
                resetTokenHash,
                now.plusMinutes(resetTokenExpirationMinutes)
        );

        otpRepository.save(otp);

        // Return the plaintext token in its own response field.
        return new PasswordResetResponse(
                "OTP verified successfully.",
                resetToken
        );
    }

    // Reset the password using the verified reset token.
    @Transactional
    public PasswordResetResponse resetPassword(
            ResetPasswordRequest request
    ) {
        if (!request.getNewPassword().equals(
                request.getConfirmPassword()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password and confirmation do not match"
            );
        }

        String email = normalizeEmail(request.getEmail());

        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(this::invalidResetTokenException);

        OffsetDateTime now = OffsetDateTime.now();

        PasswordResetOtp otp =
                otpRepository
                        .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNotNullAndResetTokenHashIsNotNullAndResetTokenExpiresAtAfterOrderByCreatedAtDesc(
                                user.getUserId(),
                                now
                        )
                        .orElseThrow(this::invalidResetTokenException);

        String providedTokenHash = sha256(request.getResetToken());

        if (!MessageDigest.isEqual(
                otp.getResetTokenHash().getBytes(StandardCharsets.UTF_8),
                providedTokenHash.getBytes(StandardCharsets.UTF_8)
        )) {
            throw invalidResetTokenException();
        }

        // Prevent reusing the current password.
        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from the current password"
            );
        }

        // Encode and update the new password.
        user.setPasswordHash(
                passwordEncoder.encode(request.getNewPassword())
        );

        // Complete the first-login password change requirement.
        user.setMustChangePassword(false);

        // Unlock the account only if it is currently locked.
        // INACTIVE accounts remain inactive.
        if (user.getAccountStatus() == AccountStatus.LOCKED) {
            user.setAccountStatus(AccountStatus.ACTIVE);
            user.setFailedLoginAttempts(0);
            user.setLockedAt(null);
        }

        // Invalidate all previously issued JWT tokens.
        user.setTokenVersion(user.getTokenVersion() + 1);

        appUserRepository.save(user);

        // Consume the reset token so it cannot be reused.
        otp.markUsed();
        otpRepository.save(otp);

        return new PasswordResetResponse(
                "Password reset successfully. Please log in again."
        );
    }

    // Send the OTP email without exposing SMTP errors to the caller.
    private boolean sendOtpEmail(
            String email,
            String fullName,
            String otp
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("Nexus - Password Reset OTP");

            helper.setText(
                    """
                    <html>
                    <body>
                        <h2>Password Reset Request</h2>
                        <p>Hello %s,</p>
                        <p>Your Nexus password reset OTP is:</p>
                        <h1>%s</h1>
                        <p>This OTP expires in %d minutes.</p>
                        <p>If you did not request this, please ignore this email.</p>
                    </body>
                    </html>
                    """.formatted(
                            escapeHtml(fullName),
                            otp,
                            otpExpirationMinutes
                    ),
                    true
            );

            mailSender.send(message);
            return true;

        } catch (MessagingException | MailException exception) {
            // Do not log the OTP, reset token, or recipient email.
            logger.warn("Password reset email could not be sent.");
            return false;
        }
    }

    private PasswordResetResponse genericResponse() {
        return new PasswordResetResponse(GENERIC_MESSAGE);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Hash reset tokens before storing them in the database.
    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8))
            );

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to process reset token",
                    exception
            );
        }
    }

    // Escape user-provided names before inserting them into HTML email content.
    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private ResponseStatusException invalidOtpException() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP"
        );
    }

    private ResponseStatusException invalidResetTokenException() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired password reset token"
        );
    }
}
