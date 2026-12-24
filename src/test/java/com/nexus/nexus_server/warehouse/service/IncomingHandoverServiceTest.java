package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncomingHandoverServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();

    @Mock private WarehouseHandoverRepository warehouseHandoverRepository;
    @Mock private WarehouseHandoverItemRepository warehouseHandoverItemRepository;
    @Mock private WarehouseAdminRepository warehouseAdminRepository;
    @Mock private WarehouseSupervisorRepository warehouseSupervisorRepository;

    private IncomingHandoverService service;

    @BeforeEach
    void setUp() {
        service = new IncomingHandoverService(warehouseHandoverRepository, warehouseHandoverItemRepository,
                new WarehouseContextService(warehouseAdminRepository, warehouseSupervisorRepository));
    }

    @Test
    void listHandovers_onlySent_queriesMyWarehouseWithThatStatus() {
        WarehouseAdmin admin = new WarehouseAdmin();
        admin.setUserId(USER_ID);
        admin.setWarehouseId(WAREHOUSE_ID);
        when(warehouseAdminRepository.findById(USER_ID)).thenReturn(Optional.of(admin));
        when(warehouseHandoverRepository.findByWarehouseIdAndStatusOrderBySentAtDesc(WAREHOUSE_ID, "SENT"))
                .thenReturn(List.of());

        assertTrue(service.listHandovers(HandoverStatus.SENT, user()).isEmpty());
        verifyNoInteractions(warehouseHandoverItemRepository);
    }

    @Test
    void listHandovers_userWithoutWarehouse_throwsAccessDenied() {
        when(warehouseAdminRepository.findById(USER_ID)).thenReturn(Optional.empty());
        when(warehouseSupervisorRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.listHandovers(null, user()));
    }

    private CustomUserDetails user() {
        AppUser user = new AppUser();
        user.setUserId(USER_ID);
        user.setRole(Role.WAREHOUSE_ADMIN);
        return new CustomUserDetails(user);
    }
}
