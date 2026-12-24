package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.manufacturer.service.OrderAllocationService;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest.AllocationLine;
import com.nexus.nexus_server.warehouse.dto.WarehouseAllocationResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WarehouseFlowServiceTest {

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();
    private static final UUID SCHEDULE_ID = UUID.randomUUID();
    private static final UUID HANDOVER_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID AGENCY_ID = UUID.randomUUID();
    private static final UUID ITEM_ID = UUID.randomUUID();

    @Mock private WarehouseAdminRepository warehouseAdminRepository;
    @Mock private DispatchScheduleRepository dispatchScheduleRepository;
    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private DispatchAllocationItemRepository dispatchAllocationItemRepository;
    @Mock private OrderAllocationService orderAllocationService;

    @InjectMocks private WarehouseFlowService service;

    private final CustomUserDetails user = mock(CustomUserDetails.class);
    private final DispatchSchedule schedule = new DispatchSchedule();

    @BeforeEach
    void setUp() {
        WarehouseAdmin admin = new WarehouseAdmin();
        admin.setUserId(ADMIN_ID);
        admin.setWarehouseId(WAREHOUSE_ID);
        schedule.setScheduleId(SCHEDULE_ID);
        schedule.setHandoverId(HANDOVER_ID);
        schedule.setWarehouseId(WAREHOUSE_ID);
        when(user.getUserId()).thenReturn(ADMIN_ID);
        lenient().when(warehouseAdminRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        lenient().when(dispatchScheduleRepository.findById(SCHEDULE_ID)).thenReturn(Optional.of(schedule));
    }

    @Test
    void createAllocation_valid_savesPendingAllocationAndOrderQuantities() {
        WarehouseAllocationResponse response = service.createAllocation(request(line(25)), user);

        assertEquals(DispatchAllocationStatus.PENDING, response.status());
        assertEquals(25, response.items().get(0).allocatedQty());
        verify(orderAllocationService)
                .recordAllocatedQuantities(HANDOVER_ID, ORDER_ID, AGENCY_ID, Map.of(ITEM_ID, 25));
        verify(dispatchAllocationRepository).save(any(DispatchAllocation.class));
    }

    @Test
    void createAllocation_orderAlreadyAllocated_throwsConflict() {
        when(dispatchAllocationRepository.existsByOrderId(ORDER_ID)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createAllocation(request(line(25)), user));
        verify(dispatchAllocationRepository, never()).save(any());
    }

    @Test
    void createAllocation_otherWarehouse_throwsAccessDenied() {
        schedule.setWarehouseId(UUID.randomUUID());

        assertThrows(AccessDeniedException.class, () -> service.createAllocation(request(line(25)), user));
    }

    @Test
    void createAllocation_notAWarehouseAdmin_throwsAccessDenied() {
        when(warehouseAdminRepository.findById(ADMIN_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.createAllocation(request(line(25)), user));
    }

    @Test
    void createAllocation_repeatedItem_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.createAllocation(request(line(10), line(15)), user));
    }

    private static AllocationLine line(int qty) {
        return new AllocationLine(ITEM_ID, qty);
    }

    private static CreateWarehouseAllocationRequest request(AllocationLine... lines) {
        return new CreateWarehouseAllocationRequest(
                SCHEDULE_ID, ORDER_ID, AGENCY_ID, null, "BAY-01", null, List.of(lines));
    }
}
