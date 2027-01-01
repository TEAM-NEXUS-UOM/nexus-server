
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.manufacturer.dto.response.ReportAllocationPreviewResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerInventoryRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerStockMovementRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportAllocationServiceTest {

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID REPORT_ID = UUID.randomUUID();

    @Mock
    private AgencyOrderRepository agencyOrderRepository;

    @Mock
    private AgencyOrderItemRepository agencyOrderItemRepository;

    @Mock
    private ManufacturerInventoryRepository inventoryRepository;

    @Mock
    private ManufacturerStockMovementRepository movementRepository;

    @Mock
    private ManufacturingAdminRepository manufacturingAdminRepository;

    @InjectMocks
    private ReportAllocationService service;

    private final Product product = product();

    @Test
    void confirm_shortStock_splitsProportionallyAcrossOrders() {
        AgencyOrderItem first = item(1, product, 60);
        AgencyOrderItem second = item(2, product, 40);

        givenReport(first, second);
        ManufacturerInventory inventory = givenInventory(product, 50, 0);

        ReportAllocationPreviewResponse response =
                service.confirm(REPORT_ID, ADMIN_ID);

        assertTrue(response.alreadyConfirmed());
        assertEquals(30, first.getManufacturerAllocatedQty());
        assertEquals(20, second.getManufacturerAllocatedQty());
        assertEquals("ALLOCATED", first.getManufacturerAllocationStatus());
        assertEquals("ALLOCATED", second.getManufacturerAllocationStatus());
        assertEquals(50, inventory.getQuantityReserved());
    }

    @Test
    void confirm_leftoverUnits_goToLargestRemainders() {
        AgencyOrderItem first = item(1, product, 10);
        AgencyOrderItem second = item(2, product, 10);
        AgencyOrderItem third = item(3, product, 15);

        givenReport(first, second, third);
        givenInventory(product, 10, 0);

        service.confirm(REPORT_ID, ADMIN_ID);

        // Exact shares are 2.86, 2.86 and 4.29.
        assertEquals(3, first.getManufacturerAllocatedQty());
        assertEquals(3, second.getManufacturerAllocatedQty());
        assertEquals(4, third.getManufacturerAllocatedQty());
    }

    @Test
    void confirm_noFreeStock_throwsConflictAndChangesNothing() {
        AgencyOrderItem item = item(1, product, 10);

        givenReport(item);
        ManufacturerInventory inventory = givenInventory(product, 5, 5);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.confirm(REPORT_ID, ADMIN_ID)
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(
                "No additional stock is available for pending items. Add stock first.",
                error.getReason()
        );
        assertEquals("PENDING", item.getManufacturerAllocationStatus());
        assertEquals(5, inventory.getQuantityReserved());

        verify(movementRepository, never()).save(any());
        verify(inventoryRepository, never()).saveAll(any());
        verify(agencyOrderItemRepository, never()).saveAll(any());
    }

    @Test
    void confirm_productWithoutInventory_allocatesZeroAndSavesNoNull() {
        Product missing = product();

        AgencyOrderItem stocked = item(1, product, 10);
        AgencyOrderItem unstocked = item(2, missing, 10);

        givenReport(stocked, unstocked);
        ManufacturerInventory inventory = givenInventory(product, 10, 0);

        doReturn(Optional.empty())
                .when(inventoryRepository)
                .findByProductIdForUpdate(missing.getProductId());

        service.confirm(REPORT_ID, ADMIN_ID);

        assertEquals(10, stocked.getManufacturerAllocatedQty());
        assertEquals(0, unstocked.getManufacturerAllocatedQty());

        verify(inventoryRepository).saveAll(List.of(inventory));
    }

    @Test
    void confirm_alreadyAllocated_doesNotReserveAgain() {
        AgencyOrderItem item = item(1, product, 10);

        item.setManufacturerAllocationStatus("ALLOCATED");
        item.setManufacturerAllocatedQty(8);

        givenReport(item);

        ManufacturerInventory inventory = inventory(product, 20, 8);

        when(inventoryRepository.findByProduct_ProductId(product.getProductId()))
                .thenReturn(Optional.of(inventory));

        ReportAllocationPreviewResponse response =
                service.confirm(REPORT_ID, ADMIN_ID);

        assertTrue(response.alreadyConfirmed());
        assertEquals(8, response.items().get(0).proposedAllocatedQty());
        assertEquals(8, inventory.getQuantityReserved());

        verify(movementRepository, never()).save(any());
        verify(inventoryRepository, never()).saveAll(any());
    }

    @Test
    void confirm_partiallyAllocated_retriesPendingItemsWithoutReservingAgain() {
        AgencyOrderItem done = item(1, product, 10);

        done.setManufacturerAllocationStatus("ALLOCATED");
        done.setManufacturerAllocatedQty(10);

        AgencyOrderItem pending = item(2, product, 10);

        givenReport(done, pending);

        ManufacturerInventory inventory = givenInventory(product, 20, 10);

        ReportAllocationPreviewResponse response =
                service.confirm(REPORT_ID, ADMIN_ID);

        assertTrue(response.alreadyConfirmed());

        // Previously allocated item must remain unchanged.
        assertEquals(10, done.getManufacturerAllocatedQty());
        assertEquals("ALLOCATED", done.getManufacturerAllocationStatus());

        // Pending item should receive the newly available stock.
        assertEquals(10, pending.getManufacturerAllocatedQty());
        assertEquals("ALLOCATED", pending.getManufacturerAllocationStatus());

        // Previously reserved stock must not be reserved again.
        assertEquals(20, inventory.getQuantityReserved());

        // Only the newly allocated item gets a reservation movement.
        verify(movementRepository, times(1)).save(any());
        verify(agencyOrderItemRepository).saveAll(anyList());
    }

    @Test
    void confirm_recordsOneReservationPerAllocatedItem() {
        AgencyOrderItem first = item(1, product, 6);
        AgencyOrderItem second = item(2, product, 4);

        givenReport(first, second);
        ManufacturerInventory inventory = givenInventory(product, 100, 0);

        service.confirm(REPORT_ID, ADMIN_ID);

        ArgumentCaptor<ManufacturerStockMovement> captor =
                ArgumentCaptor.forClass(ManufacturerStockMovement.class);

        verify(movementRepository, times(2)).save(captor.capture());

        ManufacturerStockMovement movement = captor.getAllValues().get(0);

        assertEquals("RESERVATION", movement.getMovementType());
        assertEquals("AGENCY_ORDER_ITEM", movement.getReferenceType());
        assertEquals(first.getOrderItemId(), movement.getReferenceId());
        assertEquals(6, movement.getQuantity());
        assertEquals(ADMIN_ID, movement.getPerformedBy());
        assertEquals(inventory, movement.getInventory());

        verify(agencyOrderItemRepository).saveAll(anyList());
    }

    // ---------- helpers ----------

    private void givenReport(AgencyOrderItem... items) {
        List<AgencyOrder> orders = new ArrayList<>();

        for (AgencyOrderItem item : items) {
            orders.add(item.getAgencyOrder());
        }

        when(manufacturingAdminRepository.existsById(ADMIN_ID))
                .thenReturn(true);

        when(agencyOrderRepository.findByReportIdForUpdate(REPORT_ID))
                .thenReturn(orders);

        when(agencyOrderItemRepository.findByOrderIdsForUpdate(any()))
                .thenReturn(List.of(items));
    }

    private ManufacturerInventory givenInventory(
            Product product,
            int onHand,
            int reserved
    ) {
        ManufacturerInventory inventory = inventory(product, onHand, reserved);

        doReturn(Optional.of(inventory))
                .when(inventoryRepository)
                .findByProductIdForUpdate(product.getProductId());

        return inventory;
    }

    private static ManufacturerInventory inventory(
            Product product,
            int onHand,
            int reserved
    ) {
        ManufacturerInventory inventory = new ManufacturerInventory();
        inventory.setProduct(product);
        inventory.setQuantityOnHand(onHand);
        inventory.setQuantityReserved(reserved);
        return inventory;
    }

    private static Product product() {
        Product product = new Product();
        product.setProductId(UUID.randomUUID());
        return product;
    }

    // Each item belongs to its own agency order.
    private static AgencyOrderItem item(
            int number,
            Product product,
            int requested
    ) {
        AgencyOrder order = new AgencyOrder();
        order.setOrderId(UUID.randomUUID());
        order.setStatus("CONFIRMED");

        AgencyOrderItem item = new AgencyOrderItem();
        item.setOrderItemId(new UUID(0, number));
        item.setAgencyOrder(order);
        item.setProduct(product);
        item.setRequestedQty(requested);

        return item;
    }
}
