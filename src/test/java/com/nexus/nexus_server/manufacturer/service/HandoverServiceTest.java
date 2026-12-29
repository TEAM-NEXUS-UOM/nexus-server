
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
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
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

    @InjectMocks
    private HandoverService service;

    // ---------------------------------------------------------
    // GET ALL HANDOVERS
    // ---------------------------------------------------------

    @Test
    void getHandovers_existingHandovers_returnsAllHandovers() {

        WarehouseHandover first = sentHandover(WAREHOUSE_ID);
        WarehouseHandover second = sentHandover(WAREHOUSE_ID);

        when(warehouseHandoverRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(first, second));

        when(warehouseHandoverItemRepository
                .findByWarehouseHandover_HandoverIdIn(anyCollection()))
                .thenReturn(List.of());

        List<HandoverResponse> responses = service.getHandovers();

        assertEquals(2, responses.size());
        assertEquals(first.getHandoverId(), responses.get(0).handoverId());
        assertEquals(second.getHandoverId(), responses.get(1).handoverId());

        verify(warehouseHandoverRepository).findAll(any(Sort.class));

        verify(warehouseHandoverItemRepository)
                .findByWarehouseHandover_HandoverIdIn(anyCollection());
    }

    @Test
    void getHandovers_noHandovers_returnsEmptyList() {

        when(warehouseHandoverRepository.findAll(any(Sort.class)))
                .thenReturn(List.of());

        List<HandoverResponse> responses = service.getHandovers();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(warehouseHandoverItemRepository, never())
                .findByWarehouseHandover_HandoverIdIn(anyCollection());
    }

    // ---------------------------------------------------------
    // GET HANDOVER BY ID
    // ---------------------------------------------------------

    @Test
    void getHandoverById_existingHandover_returnsHandover() {

        WarehouseHandover handover = sentHandover(WAREHOUSE_ID);

        when(warehouseHandoverRepository.findById(handover.getHandoverId()))
                .thenReturn(Optional.of(handover));

        when(warehouseHandoverItemRepository
                .findByWarehouseHandover_HandoverIdIn(anyCollection()))
                .thenReturn(List.of());

        HandoverResponse response =
                service.getHandoverById(handover.getHandoverId());

        assertNotNull(response);
        assertEquals(handover.getHandoverId(), response.handoverId());
        assertEquals(handover.getHandoverReference(), response.handoverReference());
        assertEquals(HandoverStatus.SENT.name(), response.status());
        assertNotNull(response.items());
        assertTrue(response.items().isEmpty());
    }

    @Test
    void getHandoverById_unknownHandover_throwsNotFound() {

        UUID handoverId = UUID.randomUUID();

        when(warehouseHandoverRepository.findById(handoverId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getHandoverById(handoverId)
        );

        verify(warehouseHandoverItemRepository, never())
                .findByWarehouseHandover_HandoverIdIn(anyCollection());
    }

    // ---------------------------------------------------------
    // CREATE HANDOVER
    // ---------------------------------------------------------

    @Test
    void createHandover_confirmedOrder_sendsHandoverAndMarksOrderHandedOver() {

        SapReport report = report();

        AgencyOrder order = order(
                report,
                AgencyOrderStatus.CONFIRMED
        );

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(order));

        when(warehouseHandoverRepository
                .existsBySapReport_ReportId(report.getReportId()))
                .thenReturn(false);

        when(agencyOrderItemRepository
                .findByAgencyOrder_OrderIdIn(anyCollection()))
                .thenReturn(List.of(orderItem(order, 120)));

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

        assertEquals(
                AgencyOrderStatus.HANDED_OVER.name(),
                order.getStatus()
        );
    }

    @Test
    void createHandover_orderNotConfirmed_throwsConflict() {

        AgencyOrder order = order(
                report(),
                AgencyOrderStatus.DRAFT
        );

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

        AgencyOrder first = order(
                report(),
                AgencyOrderStatus.CONFIRMED
        );

        AgencyOrder second = order(
                report(),
                AgencyOrderStatus.CONFIRMED
        );

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(first, second));

        assertThrows(
                BadRequestException.class,
                () -> service.createHandover(
                        new CreateHandoverRequest(
                                WAREHOUSE_ID,
                                List.of(
                                        first.getOrderId(),
                                        second.getOrderId()
                                )
                        ),
                        admin()
                )
        );
    }

    @Test
    void createHandover_reportAlreadyHandedOver_throwsConflict() {

        SapReport report = report();

        AgencyOrder order = order(
                report,
                AgencyOrderStatus.CONFIRMED
        );

        givenAdminAndWarehouse();

        when(agencyOrderRepository.findAllById(any()))
                .thenReturn(List.of(order));

        when(warehouseHandoverRepository
                .existsBySapReport_ReportId(report.getReportId()))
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

    // ---------------------------------------------------------
    // MARK HANDOVER AS RECEIVED
    // ---------------------------------------------------------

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

        assertEquals(
                HandoverStatus.SENT.name(),
                handover.getStatus()
        );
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

    // ---------------------------------------------------------
    // TEST HELPERS
    // ---------------------------------------------------------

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

        return item;
    }

    private CustomUserDetails admin() {

        AppUser user = new AppUser();

        user.setUserId(ADMIN_ID);
        user.setRole(Role.MANUFACTURING_ADMIN);

        return new CustomUserDetails(user);
    }
}
