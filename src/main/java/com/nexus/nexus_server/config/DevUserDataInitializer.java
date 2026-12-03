
package com.nexus.nexus_server.config;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.auth.repository.AppUserRepository;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.manufacturer.entity.ManufacturingAdmin;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.warehouse.entity.Warehouse;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "app.seed.enabled",
        havingValue = "true"
)
public class DevUserDataInitializer implements CommandLineRunner {

    private final AppUserRepository appUserRepository;
    private final WarehouseRepository warehouseRepository;
    private final WarehouseAdminRepository warehouseAdminRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;
    private final AgencyRepository agencyRepository;
    private final AgencyManagerRepository agencyManagerRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;
    private final PasswordEncoder passwordEncoder;
    private final String seedPassword;

    public DevUserDataInitializer(
            AppUserRepository appUserRepository,
            WarehouseRepository warehouseRepository,
            WarehouseAdminRepository warehouseAdminRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository,
            AgencyRepository agencyRepository,
            AgencyManagerRepository agencyManagerRepository,
            ManufacturingAdminRepository manufacturingAdminRepository,
            PasswordEncoder passwordEncoder,
            @Value("${DEV_SEED_USER_PASSWORD}") String seedPassword
    ) {
        this.appUserRepository = appUserRepository;
        this.warehouseRepository = warehouseRepository;
        this.warehouseAdminRepository = warehouseAdminRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
        this.agencyRepository = agencyRepository;
        this.agencyManagerRepository = agencyManagerRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedPassword = seedPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // Use the existing Manufacturing Admin for created_by foreign keys.
        ManufacturingAdmin manufacturingAdmin =
                manufacturingAdminRepository.findAll()
                        .stream()
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "A Manufacturing Admin must exist before seeding."
                        ));

        UUID createdBy = manufacturingAdmin.getUserId();

        // 1. Create warehouses
        Warehouse colomboWarehouse = createWarehouse(
                "W-001",
                "Colombo Main Warehouse",
                "Colombo, Sri Lanka",
                "0112345678",
                6.9271,
                79.8612,
                true,
                createdBy
        );

        createWarehouse(
                "W-002",
                "Kandy Distribution Warehouse",
                "Kandy, Sri Lanka",
                "0812345678",
                7.2906,
                80.6337,
                true,
                createdBy
        );

        createWarehouse(
                "W-003",
                "Galle Regional Warehouse",
                "Galle, Sri Lanka",
                "0912345678",
                6.0535,
                80.2210,
                false,
                createdBy
        );

        // 2. Create agencies
        Agency lankaAgency = createAgency(
                "AG002",
                "Lanka Distributors",
                "info@lankadist.lk",
                "0771234567",
                "45/3 Galle Road, Colombo, Sri Lanka",
                6.9271,
                79.8612,
                createdBy
        );

        Agency kamalAgency = createAgency(
                "AG003",
                "Kamal Distributors",
                "info@kamaladist.lk",
                "0771234568",
                "45/3 Temple Road, Colombo, Sri Lanka",
                null,
                null,
                createdBy
        );

        // 3. Create users
        AppUser warehouseAdmin = createUser(
                "Sunil Bandara",
                "sunil@centralwh.lk",
                "0771234569",
                Role.WAREHOUSE_ADMIN
        );

        AppUser warehouseSupervisor = createUser(
                "Chamari Dias",
                "chamari@centralwh.lk",
                "0771234570",
                Role.WAREHOUSE_SUPERVISOR
        );

        AppUser lankaManager = createUser(
                "Ruwan Jayasinghe",
                "manager@lankadist.lk",
                "0771234571",
                Role.AGENCY_MANAGER
        );

        AppUser kamalManager = createUser(
                "Nadeesha Wijesinghe",
                "manager@kamaladist.lk",
                "0771234572",
                Role.AGENCY_MANAGER
        );

        // 4. Create role profiles
        createWarehouseAdminProfile(
                warehouseAdmin,
                colomboWarehouse
        );

        createWarehouseSupervisorProfile(
                warehouseSupervisor,
                colomboWarehouse
        );

        createAgencyManagerProfile(
                lankaManager,
                lankaAgency
        );

        createAgencyManagerProfile(
                kamalManager,
                kamalAgency
        );

        System.out.println("Nexus development seed data initialized.");
    }

    private Warehouse createWarehouse(
            String code,
            String name,
            String address,
            String contactNumber,
            double latitude,
            double longitude,
            boolean active,
            UUID createdBy
    ) {

        return warehouseRepository.findByWarehouseCode(code)
                .orElseGet(() -> {

                    Warehouse warehouse = new Warehouse();

                    warehouse.setWarehouseCode(code);
                    warehouse.setWarehouseName(name);
                    warehouse.setAddress(address);
                    warehouse.setContactNumber(contactNumber);
                    warehouse.setLatitude(BigDecimal.valueOf(latitude));
                    warehouse.setLongitude(BigDecimal.valueOf(longitude));
                    warehouse.setActive(active);
                    warehouse.setCreatedBy(createdBy);

                    if (!active) {
                        warehouse.setDeactivatedAt(OffsetDateTime.now());
                        warehouse.setDeactivatedBy(createdBy);
                    }

                    return warehouseRepository.save(warehouse);
                });
    }

    private Agency createAgency(
            String code,
            String name,
            String email,
            String contactNumber,
            String address,
            Double latitude,
            Double longitude,
            UUID createdBy
    ) {

        return agencyRepository.findByAgencyCode(code)
                .orElseGet(() -> {

                    Agency agency = new Agency();

                    agency.setAgencyCode(code);
                    agency.setAgencyName(name);
                    agency.setEmail(email);
                    agency.setContactNumber(contactNumber);
                    agency.setAddress(address);
                    agency.setActive(true);
                    agency.setCreatedBy(createdBy);

                    if (latitude != null && longitude != null) {
                        agency.setLatitude(BigDecimal.valueOf(latitude));
                        agency.setLongitude(BigDecimal.valueOf(longitude));
                    }

                    return agencyRepository.save(agency);
                });
    }

    private AppUser createUser(
            String fullName,
            String email,
            String contactNumber,
            Role role
    ) {

        return appUserRepository.findByEmail(email)
                .map(existingUser -> {

                    if (existingUser.getRole() != role) {
                        throw new IllegalStateException(
                                "Existing user has a different role: " + email
                        );
                    }

                    return existingUser;
                })
                .orElseGet(() -> {

                    AppUser user = new AppUser();

                    user.setFullName(fullName);
                    user.setEmail(email);
                    user.setContactNumber(contactNumber);
                    user.setPasswordHash(
                            passwordEncoder.encode(seedPassword)
                    );
                    user.setRole(role);
                    user.setAccountStatus(AccountStatus.ACTIVE);

                    return appUserRepository.save(user);
                });
    }

    private void createWarehouseAdminProfile(
            AppUser user,
            Warehouse warehouse
    ) {

        if (warehouseAdminRepository.existsById(user.getUserId())) {
            return;
        }

        WarehouseAdmin profile = new WarehouseAdmin();

        profile.setUserId(user.getUserId());
        profile.setWarehouseId(warehouse.getWarehouseId());

        warehouseAdminRepository.save(profile);
    }

    private void createWarehouseSupervisorProfile(
            AppUser user,
            Warehouse warehouse
    ) {

        if (warehouseSupervisorRepository.existsById(user.getUserId())) {
            return;
        }

        WarehouseSupervisor profile = new WarehouseSupervisor();

        profile.setUserId(user.getUserId());
        profile.setWarehouseId(warehouse.getWarehouseId());

        warehouseSupervisorRepository.save(profile);
    }

    private void createAgencyManagerProfile(
            AppUser user,
            Agency agency
    ) {

        if (agencyManagerRepository.existsById(user.getUserId())) {
            return;
        }

        AgencyManager profile = new AgencyManager();

        profile.setUserId(user.getUserId());
        profile.setAgencyId(agency.getAgencyId());

        agencyManagerRepository.save(profile);
    }
}
