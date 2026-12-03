package com.nexus.nexus_server.config;

import com.nexus.nexus_server.superadmin.service.SuperAdminInitializerService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DevSuperAdminInitializer implements CommandLineRunner {

    private final SuperAdminInitializerService initializerService;

    public DevSuperAdminInitializer(
            SuperAdminInitializerService initializerService
    ) {
        this.initializerService = initializerService;
    }

    @Override
    public void run(String... args) {
        initializerService.initializeSuperAdmin();
    }
}