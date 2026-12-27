package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverItemResponse;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.service.HandoverService;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.HandoverReceivedResponse;
import com.nexus.nexus_server.warehouse.dto.ReceiveHandoverRequest;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.entity.DispatchSchedule;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.enums.DispatchScheduleStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HandoverReceiptServiceTest {

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();
    private static final UUID HANDOVER_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID AGENCY_ID = UUID.randomUUID();
    private static final UUID ORDER_ITEM_ID = UUID.randomUUID();

    @Mock private HandoverService handoverService;
    @Mock private WarehouseAdminRepository warehouseAdminRepository;
    @Mock private DispatchScheduleRepository dispatchScheduleRepository;
    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private DispatchAllocationItemRepository dispatchAllocationItemRepository;

    private HandoverReceiptService service;

    @BeforeEach
    void setUp() {
        service = new HandoverReceiptService(handoverService, warehouseAdminRepository,
                dispatchScheduleRepository, dispatchAllocationRepository, dispatchAllocationItemRepository);
    }

    @Test
    void receiveHandover_validRequest_createsScheduleAndPendingAllocationWithItems() {
        givenWarehouseAdmin();
        when(handoverService.markReceived(HANDOVER_ID, WAREHOUSE_ID, ADMIN_ID)).thenReturn(receivedHandover());
        when(dispatchAllocationRepository.findOrderIdsWithAllocation(anyCollection())).thenReturn(List.of());
        ReceiveHandoverRequest request = request(AppTime.today());

        HandoverReceivedResponse response = service.receiveHandover(HANDOVER_ID, request, user());

        ArgumentCaptor<DispatchSchedule> schedule = ArgumentCaptor.forClass(DispatchSchedule.class);
        verify(dispatchScheduleRepository).save(schedule.capture());
        assertEquals(DispatchScheduleStatus.PUBLISHED, schedule.getValue().getStatus());
        assertEquals(WAREHOUSE_ID, schedule.getValue().getWarehouseId());
        assertEquals(ADMIN_ID, schedule.getValue().getCreatedBy());

        ArgumentCaptor<DispatchAllocation> allocation = ArgumentCaptor.forClass(DispatchAllocation.class);
        verify(dispatchAllocationRepository).save(allocation.capture());
        assertEquals(DispatchAllocationStatus.PENDING, allocation.getValue().getStatus());
        assertEquals(ORDER_ID, allocation.getValue().getOrderId());
        assertEquals(AGENCY_ID, allocation.getValue().getAgencyId());
        assertEquals("BAY-05", allocation.getValue().getLoadingBay());

        ArgumentCaptor<List<DispatchAllocationItem>> items = ArgumentCaptor.forClass(List.class);
        verify(dispatchAllocationItemRepository).saveAll(items.capture());
        assertEquals(60, items.getValue().get(0).getAllocatedQty());
        assertEquals(ORDER_ITEM_ID, items.getValue().get(0).getOrderItemId());
        assertEquals(1, response.allocationIds().size());
    }

    @Test
    void receiveHandover_userIsNotWarehouseAdmin_throwsAccessDenied() {
        when(warehouseAdminRepository.findById(ADMIN_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class,
                () -> service.receiveHandover(HANDOVER_ID, request(AppTime.today()), user()));
        verifyNoInteractions(handoverService);
    }

    @Test
    void receiveHandover_scheduledDateInThePast_throwsBadRequest() {
        givenWarehouseAdmin();

        assertThrows(BadRequestException.class,
                () -> service.receiveHandover(HANDOVER_ID, request(AppTime.today().minusDays(1)), user()));
        verifyNoInteractions(handoverService);
    }

    @Test
    void receiveHandover_pickupOnAnotherDay_throwsBadRequest() {
        givenWarehouseAdmin();
        ReceiveHandoverRequest request = new ReceiveHandoverRequest(
                AppTime.today(), AppTime.now().plusDays(2), "BAY-05");

        assertThrows(BadRequestException.class, () -> service.receiveHandover(HANDOVER_ID, request, user()));
        verifyNoInteractions(handoverService);
    }

    @Test
    void receiveHandover_orderAlreadyHasAllocation_throwsConflictAndSavesNothing() {
        givenWarehouseAdmin();
        when(handoverService.markReceived(HANDOVER_ID, WAREHOUSE_ID, ADMIN_ID)).thenReturn(receivedHandover());
        when(dispatchAllocationRepository.findOrderIdsWithAllocation(anyCollection())).thenReturn(List.of(ORDER_ID));

        assertThrows(ConflictException.class,
                () -> service.receiveHandover(HANDOVER_ID, request(AppTime.today()), user()));
        verify(dispatchScheduleRepository, never()).save(any());
        verify(dispatchAllocationRepository, never()).save(any());
    }

    private void givenWarehouseAdmin() {
        WarehouseAdmin admin = new WarehouseAdmin();
        admin.setUserId(ADMIN_ID);
        admin.setWarehouseId(WAREHOUSE_ID);
        when(warehouseAdminRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
    }

    /** Pickup is one hour from now, but forced onto the given date so it passes the same-day rule. */
    private ReceiveHandoverRequest request(LocalDate date) {
        OffsetDateTime pickup = date.atTime(10, 0).atZone(AppTime.ZONE).toOffsetDateTime();
        return new ReceiveHandoverRequest(date, pickup, "BAY-05");
    }

    private HandoverResponse receivedHandover() {
        HandoverItemResponse item = new HandoverItemResponse(
                UUID.randomUUID(), ORDER_ITEM_ID, ORDER_ID, AGENCY_ID, "Dealer A",
                UUID.randomUUID(), "Milk Powder 400g", 60);
        return new HandoverResponse(HANDOVER_ID, "HO-TEST", UUID.randomUUID(), WAREHOUSE_ID,
                "RECEIVED", AppTime.now(), AppTime.now(), List.of(item));
    }

    private CustomUserDetails user() {
        AppUser appUser = new AppUser();
        appUser.setUserId(ADMIN_ID);
        appUser.setRole(Role.WAREHOUSE_ADMIN);
        return new CustomUserDetails(appUser);
    }
}
