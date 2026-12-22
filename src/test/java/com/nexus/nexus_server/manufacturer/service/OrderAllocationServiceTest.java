package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class OrderAllocationServiceTest {

    private static final UUID HANDOVER_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID AGENCY_ID = UUID.randomUUID();
    private static final UUID ITEM_ID = UUID.randomUUID();

    @Mock private AgencyOrderRepository agencyOrderRepository;
    @Mock private WarehouseHandoverRepository warehouseHandoverRepository;
    @Mock private WarehouseHandoverItemRepository warehouseHandoverItemRepository;

    @InjectMocks private OrderAllocationService service;

    private final WarehouseHandover handover = new WarehouseHandover();
    private final AgencyOrder order = new AgencyOrder();
    private final AgencyOrderItem orderItem = new AgencyOrderItem();

    @BeforeEach
    void setUp() {
        handover.setStatus("RECEIVED");
        Agency agency = new Agency();
        agency.setAgencyId(AGENCY_ID);
        order.setOrderId(ORDER_ID);
        order.setAgency(agency);
        order.setStatus("HANDED_OVER");
        orderItem.setOrderItemId(ITEM_ID);
        orderItem.setAgencyOrder(order);
        orderItem.setRequestedQty(50);
        WarehouseHandoverItem handoverItem = new WarehouseHandoverItem();
        handoverItem.setAgencyOrderItem(orderItem);
        handoverItem.setQuantity(40);

        lenient().when(warehouseHandoverRepository.findById(HANDOVER_ID)).thenReturn(Optional.of(handover));
        lenient().when(agencyOrderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        lenient().when(warehouseHandoverItemRepository.findByWarehouseHandover_HandoverIdIn(List.of(HANDOVER_ID)))
                .thenReturn(List.of(handoverItem));
    }

    @Test
    void record_valid_setsAllocatedQuantity() {
        record(AGENCY_ID, ITEM_ID, 40);

        assertEquals(40, orderItem.getAllocatedQty());
    }

    @Test
    void record_moreThanHandedOver_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> record(AGENCY_ID, ITEM_ID, 41));
    }

    @Test
    void record_unknownItem_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> record(AGENCY_ID, UUID.randomUUID(), 1));
    }

    @Test
    void record_otherAgency_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> record(UUID.randomUUID(), ITEM_ID, 1));
    }

    @Test
    void record_handoverNotReceived_throwsConflict() {
        handover.setStatus("SENT");

        assertThrows(ConflictException.class, () -> record(AGENCY_ID, ITEM_ID, 1));
    }

    private void record(UUID agencyId, UUID itemId, int qty) {
        service.recordAllocatedQuantities(HANDOVER_ID, ORDER_ID, agencyId, Map.of(itemId, qty));
    }
}
