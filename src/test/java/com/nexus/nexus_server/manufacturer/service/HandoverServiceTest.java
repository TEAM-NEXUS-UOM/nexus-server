
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.dto.request.CreateHandoverRequest;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerInventoryRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerStockMovementRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HandoverServiceTest {

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();

    @Mock
    private WarehouseHandoverRepository warehouseHandoverRepository;

    @Mock
    private WarehouseHandoverItemRepository warehouseHandoverItemRepository;

    @Mock
    private AgencyOrderRepository agencyOrderRepository;

    @Mock
    private AgencyOrderItemRepository agencyOrderItemRepository;

    @Mock
    private ManufacturingAdminRepository manufacturingAdminRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private ManufacturerInventoryRepository inventoryRepository;

    @Mock
    private ManufacturerStockMovementRepository movementRepository;

    @InjectMocks
    private HandoverService service;

    @Test
    void createHandover_confirmedOrder_sendsHandoverAndMarksOrderHandedOver() {
        SapReport report = report();
        AgencyOrder order = order(report, AgencyOrderStatus.CONFIRMED);

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(order));

        when(agencyOrderRepository.findByReportIdForUpdate(report.getReportId()))
                .thenReturn(List.of(order));

        when(warehouseHandoverRepository.existsBySapReport_ReportId(report.getReportId()))
                .thenReturn(false);

        AgencyOrderItem item = orderItem(order, 120);

        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(anyCollection()))
                .thenReturn(List.of(item));

        givenInventory(item.getProduct(), 200, 150);

        HandoverResponse response = service.createHandover(
                new CreateHandoverRequest(
                        WAREHOUSE_ID,
                        List.of(order.getOrderId())
                ),
                admin()
        );

        assertEquals(HandoverStatus.SENT.name(), response.status());
        assertTrue(response.handoverReference().startsWith("HO-"));
        assertEquals(120, response.items().get(0).quantity());
        assertEquals(AgencyOrderStatus.HANDED_OVER.name(), order.getStatus());
    }

    @Test
    void createHandover_orderNotConfirmed_throwsConflict() {
        AgencyOrder order = order(report(), AgencyOrderStatus.DRAFT);

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(order));

        assertThrows(
                ConflictException.class,
                () -> service.createHandover(
                        new CreateHandoverRequest(
                                WAREHOUSE_ID,
                                List.of(order.getOrderId())
                        ),
                        admin()
                )
        );

        verify(warehouseHandoverRepository, never()).save(any());
    }

    @Test
    void createHandover_ordersFromDifferentReports_throwsBadRequest() {
        AgencyOrder first = order(report(), AgencyOrderStatus.CONFIRMED);
        AgencyOrder second = order(report(), AgencyOrderStatus.CONFIRMED);

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(first, second));

        assertThrows(
                BadRequestException.class,
                () -> service.createHandover(
                        new CreateHandoverRequest(
                                WAREHOUSE_ID,
                                List.of(first.getOrderId(), second.getOrderId())
                        ),
                        admin()
                )
        );
    }

    @Test
    void createHandover_reportAlreadyHandedOver_throwsConflict() {
        SapReport report = report();
        AgencyOrder order = order(report, AgencyOrderStatus.CONFIRMED);

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(order));

        when(agencyOrderRepository.findByReportIdForUpdate(report.getReportId()))
                .thenReturn(List.of(order));

        when(warehouseHandoverRepository.existsBySapReport_ReportId(report.getReportId()))
                .thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> service.createHandover(
                        new CreateHandoverRequest(
                                WAREHOUSE_ID,
                                List.of(order.getOrderId())
                        ),
                        admin()
                )
        );
    }

    @Test
    void createHandover_notAManufacturingAdmin_throwsAccessDenied() {
        when(manufacturingAdminRepository.existsById(ADMIN_ID))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> service.createHandover(
                        new CreateHandoverRequest(
                                WAREHOUSE_ID,
                                List.of(UUID.randomUUID())
                        ),
                        admin()
                )
        );
    }

    @Test
    void createHandover_partialReportOrders_throwsConflictAndWritesNothing() {
        SapReport report = report();

        AgencyOrder first = order(report, AgencyOrderStatus.CONFIRMED);
        AgencyOrder second = order(report, AgencyOrderStatus.CONFIRMED);

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(first));

        when(agencyOrderRepository.findByReportIdForUpdate(report.getReportId()))
                .thenReturn(List.of(first, second));

        assertThrows(
                ConflictException.class,
                () -> create(List.of(first))
        );

        verify(warehouseHandoverRepository, never()).save(any());
        verify(warehouseHandoverItemRepository, never()).saveAll(any());
        verify(movementRepository, never()).save(any());
        verify(inventoryRepository, never()).saveAll(any());
    }

    // ---------- stock deduction ----------

    @Test
    void createHandover_deductsStockAndRecordsStockOut() {
        AgencyOrder order = order(report(), AgencyOrderStatus.CONFIRMED);
        AgencyOrderItem item = orderItem(order, 120);

        givenHandover(List.of(order), List.of(item));

        ManufacturerInventory inventory =
                givenInventory(item.getProduct(), 200, 150);

        UUID handoverId = UUID.randomUUID();

        when(warehouseHandoverRepository.save(any())).thenAnswer(invocation -> {
            invocation.<WarehouseHandover>getArgument(0)
                    .setHandoverId(handoverId);
            return invocation.getArgument(0);
        });

        create(List.of(order));

        assertEquals(80, inventory.getQuantityOnHand());
        assertEquals(30, inventory.getQuantityReserved());

        ArgumentCaptor<ManufacturerStockMovement> movement =
                ArgumentCaptor.forClass(ManufacturerStockMovement.class);

        verify(movementRepository).save(movement.capture());

        assertEquals("STOCK_OUT", movement.getValue().getMovementType());
        assertEquals("HANDOVER", movement.getValue().getReferenceType());
        assertEquals(handoverId, movement.getValue().getReferenceId());
        assertEquals(120, movement.getValue().getQuantity());
        assertEquals(ADMIN_ID, movement.getValue().getPerformedBy());
        assertSame(inventory, movement.getValue().getInventory());
    }

    @Test
    void createHandover_sameProductInTwoOrders_deductsOneTotal() {
        SapReport report = report();

        AgencyOrder first = order(report, AgencyOrderStatus.CONFIRMED);
        AgencyOrder second = order(report, AgencyOrderStatus.CONFIRMED);

        AgencyOrderItem firstItem = orderItem(first, 30);
        AgencyOrderItem secondItem = orderItem(second, 50);

        secondItem.setProduct(firstItem.getProduct());

        givenHandover(
                List.of(first, second),
                List.of(firstItem, secondItem)
        );

        ManufacturerInventory inventory =
                givenInventory(firstItem.getProduct(), 100, 80);

        create(List.of(first, second));

        assertEquals(20, inventory.getQuantityOnHand());
        assertEquals(0, inventory.getQuantityReserved());

        verify(inventoryRepository).findByProductIdForUpdate(
                firstItem.getProduct().getProductId()
        );

        ArgumentCaptor<ManufacturerStockMovement> movement =
                ArgumentCaptor.forClass(ManufacturerStockMovement.class);

        verify(movementRepository).save(movement.capture());

        assertEquals(80, movement.getValue().getQuantity());
    }

    @Test
    void createHandover_missingInventory_throwsConflictAndWritesNothing() {
        AgencyOrder order = order(report(), AgencyOrderStatus.CONFIRMED);
        AgencyOrderItem item = orderItem(order, 10);

        givenHandover(List.of(order), List.of(item));

        doReturn(Optional.empty())
                .when(inventoryRepository)
                .findByProductIdForUpdate(item.getProduct().getProductId());

        assertThrows(
                ConflictException.class,
                () -> create(List.of(order))
        );

        assertNothingWritten(order);
    }

    @Test
    void createHandover_insufficientOnHand_throwsConflictAndWritesNothing() {
        assertShortStockRejected(5, 10);
    }

    @Test
    void createHandover_insufficientReserved_throwsConflictAndWritesNothing() {
        assertShortStockRejected(100, 5);
    }

    @Test
    void createHandover_secondProductShort_leavesFirstProductUntouched() {
        AgencyOrder order = order(report(), AgencyOrderStatus.CONFIRMED);

        AgencyOrderItem first = orderItem(order, 10);
        AgencyOrderItem second = orderItem(order, 10);

        // Products are locked in ID order, so the short one must sort last.
        first.getProduct().setProductId(new UUID(0, 1));
        second.getProduct().setProductId(new UUID(0, 2));

        givenHandover(List.of(order), List.of(first, second));

        ManufacturerInventory enough =
                givenInventory(first.getProduct(), 50, 20);

        givenInventory(second.getProduct(), 0, 0);

        assertThrows(
                ConflictException.class,
                () -> create(List.of(order))
        );

        assertEquals(50, enough.getQuantityOnHand());
        assertEquals(20, enough.getQuantityReserved());

        assertNothingWritten(order);
    }

    // ---------- helpers ----------

    private void assertShortStockRejected(int onHand, int reserved) {
        AgencyOrder order = order(report(), AgencyOrderStatus.CONFIRMED);
        AgencyOrderItem item = orderItem(order, 10);

        givenHandover(List.of(order), List.of(item));

        ManufacturerInventory inventory =
                givenInventory(item.getProduct(), onHand, reserved);

        assertThrows(
                ConflictException.class,
                () -> create(List.of(order))
        );

        assertEquals(onHand, inventory.getQuantityOnHand());
        assertEquals(reserved, inventory.getQuantityReserved());

        assertNothingWritten(order);
    }

    private void assertNothingWritten(AgencyOrder order) {
        assertEquals(
                AgencyOrderStatus.CONFIRMED.name(),
                order.getStatus()
        );

        verify(warehouseHandoverRepository, never()).save(any());
        verify(warehouseHandoverItemRepository, never()).saveAll(any());
        verify(movementRepository, never()).save(any());
        verify(inventoryRepository, never()).saveAll(any());
    }

    private void givenHandover(
            List<AgencyOrder> orders,
            List<AgencyOrderItem> items
    ) {
        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(orders);

        SapReport report = orders.get(0).getSapReport();

        when(agencyOrderRepository.findByReportIdForUpdate(report.getReportId()))
                .thenReturn(orders);

        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(anyCollection()))
                .thenReturn(items);
    }

    private ManufacturerInventory givenInventory(
            Product product,
            int onHand,
            int reserved
    ) {
        ManufacturerInventory inventory = new ManufacturerInventory();

        inventory.setProduct(product);
        inventory.setQuantityOnHand(onHand);
        inventory.setQuantityReserved(reserved);

        doReturn(Optional.of(inventory))
                .when(inventoryRepository)
                .findByProductIdForUpdate(product.getProductId());

        return inventory;
    }

    private HandoverResponse create(List<AgencyOrder> orders) {
        return service.createHandover(
                new CreateHandoverRequest(
                        WAREHOUSE_ID,
                        orders.stream()
                                .map(AgencyOrder::getOrderId)
                                .toList()
                ),
                admin()
        );
    }

    @Test
    void markReceived_sentHandoverOfMyWarehouse_becomesReceived() {
        WarehouseHandover handover = sentHandover(WAREHOUSE_ID);

        when(warehouseHandoverRepository.findById(handover.getHandoverId()))
                .thenReturn(Optional.of(handover));

        when(warehouseHandoverItemRepository
                .findByWarehouseHandover_HandoverIdIn(anyCollection()))
                .thenReturn(List.of());

        HandoverResponse response = service.markReceived(
                handover.getHandoverId(),
                WAREHOUSE_ID,
                ADMIN_ID
        );

        assertEquals(HandoverStatus.RECEIVED.name(), response.status());
        assertEquals(ADMIN_ID, handover.getReceivedBy());
        assertNotNull(handover.getReceivedAt());
    }

    @Test
    void markReceived_handoverOfAnotherWarehouse_throwsAccessDenied() {
        WarehouseHandover handover = sentHandover(UUID.randomUUID());

        when(warehouseHandoverRepository.findById(handover.getHandoverId()))
                .thenReturn(Optional.of(handover));

        assertThrows(
                AccessDeniedException.class,
                () -> service.markReceived(
                        handover.getHandoverId(),
                        WAREHOUSE_ID,
                        ADMIN_ID
                )
        );

        assertEquals(HandoverStatus.SENT.name(), handover.getStatus());
    }

    @Test
    void markReceived_alreadyReceived_throwsConflict() {
        WarehouseHandover handover = sentHandover(WAREHOUSE_ID);
        handover.setStatus(HandoverStatus.RECEIVED.name());

        when(warehouseHandoverRepository.findById(handover.getHandoverId()))
                .thenReturn(Optional.of(handover));

        assertThrows(
                ConflictException.class,
                () -> service.markReceived(
                        handover.getHandoverId(),
                        WAREHOUSE_ID,
                        ADMIN_ID
                )
        );
    }

    @Test
    void markReceived_unknownHandover_throwsNotFound() {
        UUID handoverId = UUID.randomUUID();

        when(warehouseHandoverRepository.findById(handoverId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.markReceived(
                        handoverId,
                        WAREHOUSE_ID,
                        ADMIN_ID
                )
        );
    }

    private WarehouseHandover sentHandover(UUID warehouseId) {
        WarehouseHandover handover = new WarehouseHandover();

        handover.setHandoverId(UUID.randomUUID());
        handover.setHandoverReference("HO-TEST");
        handover.setSapReport(report());
        handover.setWarehouseId(warehouseId);
        handover.setStatus(HandoverStatus.SENT.name());
        handover.setSentAt(AppTime.now());

        return handover;
    }

    private void givenAdminAndWarehouse() {
        when(manufacturingAdminRepository.existsById(ADMIN_ID))
                .thenReturn(true);

        when(warehouseRepository.existsById(WAREHOUSE_ID))
                .thenReturn(true);
    }

    private SapReport report() {
        SapReport report = new SapReport();
        report.setReportId(UUID.randomUUID());
        return report;
    }

    private AgencyOrder order(
            SapReport report,
            AgencyOrderStatus status
    ) {
        Agency agency = new Agency();

        agency.setAgencyId(UUID.randomUUID());
        agency.setAgencyName("AG-DEV-01");

        AgencyOrder order = new AgencyOrder();

        order.setOrderId(UUID.randomUUID());
        order.setSapReport(report);
        order.setAgency(agency);
        order.setStatus(status.name());

        return order;
    }

    private AgencyOrderItem orderItem(
            AgencyOrder order,
            int quantity
    ) {
        Product product = new Product();

        product.setProductId(UUID.randomUUID());
        product.setProductName("Biscuits 100g");

        AgencyOrderItem item = new AgencyOrderItem();

        item.setOrderItemId(UUID.randomUUID());
        item.setAgencyOrder(order);
        item.setProduct(product);
        item.setRequestedQty(quantity);
        item.setManufacturerAllocationStatus("ALLOCATED");
        item.setManufacturerAllocatedQty(quantity);

        return item;
    }

    private CustomUserDetails admin() {
        AppUser user = new AppUser();

        user.setUserId(ADMIN_ID);
        user.setRole(Role.MANUFACTURING_ADMIN);

        return new CustomUserDetails(user);
    }
}
