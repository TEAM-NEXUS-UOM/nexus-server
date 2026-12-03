package com.nexus.nexus_server.superadmin.service;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.superadmin.entity.SuperAdmin;
import com.nexus.nexus_server.superadmin.repository.SuperAdminRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperAdminInitializerService {

    private final AppUserRepository appUserRepository;
    private final SuperAdminRepository superAdminRepository;
    private final PasswordEncoder passwordEncoder;

    public SuperAdminInitializerService(
            AppUserRepository appUserRepository,
            SuperAdminRepository superAdminRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.superAdminRepository = superAdminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void initializeSuperAdmin() {

        if (superAdminRepository.count() > 0) {
            return;
        }

        // Create AppUser
        AppUser appUser = new AppUser();

        appUser.setFullName("Nexus Super Admin");
        appUser.setEmail("superadmin@nexus.lk");
        appUser.setContactNumber("0771234567");
        appUser.setNic(null);

        // Encode password using BCrypt
        appUser.setPasswordHash(
                passwordEncoder.encode("Nexus@123")
        );

        appUser.setRole(Role.SUPER_ADMIN);
        appUser.setAccountStatus(AccountStatus.ACTIVE);

        // Save AppUser first
        AppUser savedAppUser = appUserRepository.save(appUser);

        // Create SuperAdmin record using the same user ID
        SuperAdmin superAdmin = new SuperAdmin();
        superAdmin.setUserId(savedAppUser.getUserId());

        // Save SuperAdmin
        superAdminRepository.save(superAdmin);
    }
}