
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

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordResetOtpRepository otpRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JavaMailSender mailSender;

    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        passwordResetService = new PasswordResetService(
                appUserRepository,
                otpRepository,
                passwordEncoder,
                mailSender,
                5,
                3,
                5,
                10,
                "no-reply@nexus.local"
        );
    }

    @Test
    void forgotPassword_existingUser_sendsAndStoresOtp() throws Exception {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        when(appUserRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.countByUser_UserIdAndCreatedAtAfter(
                eq(user.getUserId()),
                any(OffsetDateTime.class)
        )).thenReturn(0L);

        when(mailSender.createMimeMessage())
                .thenReturn(createMimeMessage());

        when(passwordEncoder.encode(any(String.class)))
                .thenReturn("encoded-otp");

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("  USER@EXAMPLE.COM  ");

        PasswordResetResponse response =
                passwordResetService.forgotPassword(request);

        assertNotNull(response);

        ArgumentCaptor<String> otpCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(passwordEncoder).encode(otpCaptor.capture());

        assertTrue(otpCaptor.getValue().matches("[0-9]{6}"));

        ArgumentCaptor<PasswordResetOtp> otpCaptorEntity =
                ArgumentCaptor.forClass(PasswordResetOtp.class);

        verify(otpRepository).save(otpCaptorEntity.capture());

        PasswordResetOtp savedOtp = otpCaptorEntity.getValue();

        assertEquals(user, savedOtp.getUser());
        assertEquals("encoded-otp", savedOtp.getOtpHash());
        assertTrue(savedOtp.getExpiresAt().isAfter(OffsetDateTime.now()));

        verify(mailSender).send(any(MimeMessage.class));
        verify(otpRepository).invalidateUnusedOtps(user.getUserId());
    }

    @Test
    void forgotPassword_unknownEmail_returnsGenericResponse() {
        when(appUserRepository.findByEmailForUpdate("unknown@example.com"))
                .thenReturn(Optional.empty());

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unknown@example.com");

        PasswordResetResponse response =
                passwordResetService.forgotPassword(request);

        assertNotNull(response);

        verifyNoInteractions(mailSender);
        verify(otpRepository, never())
                .save(any(PasswordResetOtp.class));
    }

    @Test
    void forgotPassword_requestLimitReached_doesNotSendAnotherOtp() {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        when(appUserRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.countByUser_UserIdAndCreatedAtAfter(
                eq(user.getUserId()),
                any(OffsetDateTime.class)
        )).thenReturn(3L);

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("user@example.com");

        PasswordResetResponse response =
                passwordResetService.forgotPassword(request);

        assertNotNull(response);

        verifyNoInteractions(mailSender);
        verify(passwordEncoder, never()).encode(any(String.class));
        verify(otpRepository, never())
                .save(any(PasswordResetOtp.class));
        verify(otpRepository, never())
                .invalidateUnusedOtps(any(UUID.class));
    }

    @Test
    void forgotPassword_emailDeliveryFails_doesNotSaveNewOtp() {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        when(appUserRepository.findByEmailForUpdate("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.countByUser_UserIdAndCreatedAtAfter(
                eq(user.getUserId()),
                any(OffsetDateTime.class)
        )).thenReturn(0L);

        when(mailSender.createMimeMessage())
                .thenReturn(createMimeMessage());

        doThrow(new MailSendException("SMTP unavailable"))
                .when(mailSender)
                .send(any(MimeMessage.class));

        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("user@example.com");

        PasswordResetResponse response =
                passwordResetService.forgotPassword(request);

        assertNotNull(response);

        verify(otpRepository, never())
                .save(any(PasswordResetOtp.class));

        verify(otpRepository, never())
                .invalidateUnusedOtps(any(UUID.class));

        verify(passwordEncoder, never()).encode(any(String.class));
    }

    @Test
    void verifyOtp_validOtp_marksOtpVerifiedAndCreatesResetToken() {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        PasswordResetOtp otp = new PasswordResetOtp(
                UUID.randomUUID(),
                user,
                "encoded-otp",
                OffsetDateTime.now().plusMinutes(5)
        );

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository
                .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                        eq(user.getUserId()),
                        any(OffsetDateTime.class)
                )).thenReturn(Optional.of(otp));

        when(passwordEncoder.matches("123456", "encoded-otp"))
                .thenReturn(true);

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("123456");

        PasswordResetResponse response =
                passwordResetService.verifyOtp(request);

        assertNotNull(response);
        assertNotNull(otp.getVerifiedAt());
        assertNotNull(otp.getResetTokenHash());
        assertTrue(otp.getResetTokenExpiresAt().isAfter(OffsetDateTime.now()));
        assertNull(otp.getUsedAt());

        verify(otpRepository).save(otp);
    }

    @Test
    void verifyOtp_invalidOtp_incrementsFailedAttempts() {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        PasswordResetOtp otp = new PasswordResetOtp(
                UUID.randomUUID(),
                user,
                "encoded-otp",
                OffsetDateTime.now().plusMinutes(5)
        );

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository
                .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                        eq(user.getUserId()),
                        any(OffsetDateTime.class)
                )).thenReturn(Optional.of(otp));

        when(passwordEncoder.matches("999999", "encoded-otp"))
                .thenReturn(false);

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("999999");

        assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.verifyOtp(request)
        );

        assertEquals(1, otp.getFailedAttempts());
        assertNull(otp.getUsedAt());

        verify(otpRepository).save(otp);
    }

    @Test
    void verifyOtp_maximumFailedAttempts_marksOtpUsed() {
        AppUser user = createUser(AccountStatus.ACTIVE, 0);

        PasswordResetOtp otp = new PasswordResetOtp(
                UUID.randomUUID(),
                user,
                "encoded-otp",
                OffsetDateTime.now().plusMinutes(5)
        );

        for (int i = 0; i < 4; i++) {
            otp.incrementFailedAttempts();
        }

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository
                .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                        eq(user.getUserId()),
                        any(OffsetDateTime.class)
                )).thenReturn(Optional.of(otp));

        when(passwordEncoder.matches("999999", "encoded-otp"))
                .thenReturn(false);

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("999999");

        assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.verifyOtp(request)
        );

        assertEquals(5, otp.getFailedAttempts());
        assertNotNull(otp.getUsedAt());

        verify(otpRepository).save(otp);
    }

    @Test
    void verifyOtp_unknownEmail_rejectsRequest() {
        when(appUserRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("unknown@example.com");
        request.setOtp("123456");

        assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.verifyOtp(request)
        );

        verify(otpRepository, never()).save(any(PasswordResetOtp.class));
    }

    @Test
    void resetPassword_lockedUser_unlocksAccountAndClearsFailedAttempts()
            throws Exception {

        AppUser user = createUser(AccountStatus.LOCKED, 4);

        PasswordResetOtp otp =
                createVerifiedOtp(user, "valid-reset-token");

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository
                .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNotNullAndResetTokenHashIsNotNullAndResetTokenExpiresAtAfterOrderByCreatedAtDesc(
                        eq(user.getUserId()),
                        any(OffsetDateTime.class)
                )).thenReturn(Optional.of(otp));

        when(passwordEncoder.matches("newPassword123", "old-password-hash"))
                .thenReturn(false);

        when(passwordEncoder.encode("newPassword123"))
                .thenReturn("new-password-hash");

        when(appUserRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PasswordResetResponse response =
                passwordResetService.resetPassword(
                        createRequest("valid-reset-token")
                );

        assertNotNull(response);
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedAt());
        assertEquals("new-password-hash", user.getPasswordHash());
        assertFalse(user.isMustChangePassword());
        assertEquals(1, user.getTokenVersion());
        assertNotNull(otp.getUsedAt());

        verify(appUserRepository).save(user);
        verify(otpRepository).save(otp);
    }

    @Test
    void resetPassword_inactiveUserRemainsInactive() throws Exception {
        AppUser user = createUser(AccountStatus.INACTIVE, 4);

        OffsetDateTime originalLockedAt = user.getLockedAt();

        PasswordResetOtp otp =
                createVerifiedOtp(user, "valid-reset-token");

        when(appUserRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository
                .findTopByUser_UserIdAndUsedAtIsNullAndVerifiedAtIsNotNullAndResetTokenHashIsNotNullAndResetTokenExpiresAtAfterOrderByCreatedAtDesc(
                        eq(user.getUserId()),
                        any(OffsetDateTime.class)
                )).thenReturn(Optional.of(otp));

        when(passwordEncoder.matches("newPassword123", "old-password-hash"))
                .thenReturn(false);

        when(passwordEncoder.encode("newPassword123"))
                .thenReturn("new-password-hash");

        when(appUserRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(otpRepository.save(any(PasswordResetOtp.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PasswordResetResponse response =
                passwordResetService.resetPassword(
                        createRequest("valid-reset-token")
                );

        assertNotNull(response);
        assertEquals(AccountStatus.INACTIVE, user.getAccountStatus());
        assertEquals(4, user.getFailedLoginAttempts());
        assertEquals(originalLockedAt, user.getLockedAt());
        assertEquals("new-password-hash", user.getPasswordHash());
        assertFalse(user.isMustChangePassword());
        assertEquals(1, user.getTokenVersion());
        assertNotNull(otp.getUsedAt());

        verify(appUserRepository).save(user);
        verify(otpRepository).save(otp);
    }

    private AppUser createUser(
            AccountStatus status,
            int failedAttempts
    ) {
        AppUser user = new AppUser();

        user.setUserId(UUID.randomUUID());
        user.setFullName("Test User");
        user.setEmail("user@example.com");
        user.setPasswordHash("old-password-hash");
        user.setAccountStatus(status);
        user.setFailedLoginAttempts(failedAttempts);
        user.setLockedAt(OffsetDateTime.now().minusMinutes(10));
        user.setTokenVersion(0);
        user.setMustChangePassword(true);

        return user;
    }

    private PasswordResetOtp createVerifiedOtp(
            AppUser user,
            String resetToken
    ) throws Exception {

        PasswordResetOtp otp = new PasswordResetOtp(
                UUID.randomUUID(),
                user,
                "otp-hash",
                OffsetDateTime.now().plusMinutes(5)
        );

        otp.markVerified(
                sha256(resetToken),
                OffsetDateTime.now().plusMinutes(10)
        );

        return otp;
    }

    private ResetPasswordRequest createRequest(String resetToken) {
        ResetPasswordRequest request = new ResetPasswordRequest();

        request.setEmail("user@example.com");
        request.setResetToken(resetToken);
        request.setNewPassword("newPassword123");
        request.setConfirmPassword("newPassword123");

        return request;
    }

    private MimeMessage createMimeMessage() {
        return new MimeMessage(
                Session.getInstance(new Properties())
        );
    }

    private String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(
                value.getBytes(StandardCharsets.UTF_8)
        );

        StringBuilder result = new StringBuilder();

        for (byte b : hash) {
            result.append(String.format("%02x", b));
        }

        return result.toString();
    }
}
