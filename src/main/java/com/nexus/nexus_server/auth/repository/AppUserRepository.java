
package com.nexus.nexus_server.auth.repository;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndUserIdNot(String email, UUID userId);

    boolean existsByNic(String nic);

    List<AppUser> findAllByRoleOrderByCreatedAtDesc(Role role);

    // Lock the user row to serialize password-reset requests.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT user
            FROM AppUser user
            WHERE user.email = :email
            """)
    Optional<AppUser> findByEmailForUpdate(
            @Param("email") String email
    );

    // Increment failed login attempts and lock the account on the fourth failure.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE app_user
            SET failed_login_attempts = failed_login_attempts + 1,
                account_status = CASE
                    WHEN failed_login_attempts + 1 >= 4 THEN 'LOCKED'
                    ELSE account_status
                END,
                locked_at = CASE
                    WHEN failed_login_attempts + 1 >= 4 THEN CURRENT_TIMESTAMP
                    ELSE locked_at
                END
            WHERE email = :email
              AND role <> 'SUPER_ADMIN'
              AND account_status = 'ACTIVE'
            """, nativeQuery = true)
    int incrementFailedLoginAttempts(@Param("email") String email);

    // Reset failed attempts after a successful login.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE app_user
            SET failed_login_attempts = 0,
                locked_at = NULL
            WHERE user_id = :userId
              AND role <> 'SUPER_ADMIN'
            """, nativeQuery = true)
    int resetFailedLoginAttempts(@Param("userId") UUID userId);

    // Unlock only locked Manufacturer Admin accounts.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE app_user
            SET account_status = 'ACTIVE',
                failed_login_attempts = 0,
                locked_at = NULL
            WHERE user_id = :userId
              AND role = 'MANUFACTURING_ADMIN'
              AND account_status = 'LOCKED'
            """, nativeQuery = true)
    int unlockLockedAccount(@Param("userId") UUID userId);
}
