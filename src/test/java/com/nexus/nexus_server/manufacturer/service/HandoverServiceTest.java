package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.manufacturer.dto.CreateHandoverRequest;
import com.nexus.nexus_server.manufacturer.dto.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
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
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HandoverServiceTest {

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID WAREHOUSE_ID = UUID.randomUUID();

    @Mock private WarehouseHandoverRepository warehouseHandoverRepository;
    @Mock private WarehouseHandoverItemRepository warehouseHandoverItemRepository;
    @Mock private AgencyOrderRepository agencyOrderRepository;
    @Mock private AgencyOrderItemRepository agencyOrderItemRepository;
    @Mock private ManufacturingAdminRepository manufacturingAdminRepository;
    @Mock private WarehouseRepository warehouseRepository;

    @InjectMocks private HandoverService service;

    @Test
    void createHandover_confirmedOrder_sendsHandoverAndMarksOrderHandedOver() {
        SapReport report = report();
        AgencyOrder order = order(report, AgencyOrderStatus.CONFIRMED);
        givenAdminAndWarehouse();
        when(agencyOrderRepository.findAllById(any())).thenReturn(List.of(order));
        when(warehouseHandoverRepository.existsBySapReport_ReportId(report.getReportId())).thenReturn(false);
        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(anyCollection()))
                .thenReturn(List.of(orderItem(order, 120)));

        HandoverResponse response = service.createHandover(
                new CreateHandoverRequest(WAREHOUSE_ID, List.of(order.getOrderId())), admin());

        assertEquals(HandoverStatus.SENT.name(), response.status());
        assertTrue(response.handoverReference().startsWith("HO-"));
        assertEquals(120, response.items().get(0).quantity());
        assertEquals(AgencyOrderStatus.HANDED_OVER.name(), order.getStatus());
    }

    @Test
    void createHandover_orderNotConfirmed_throwsConflict() {
        AgencyOrder order = order(report(), AgencyOrderStatus.DRAFT);
        givenAdminAndWarehouse();
        when(agencyOrderRepository.findAllById(any())).thenReturn(List.of(order));

        assertThrows(ConflictException.class, () -> service.createHandover(
                new CreateHandoverRequest(WAREHOUSE_ID, List.of(order.getOrderId())), admin()));
        verify(warehouseHandoverRepository, never()).save(any());
    }

    @Test
    void createHandover_ordersFromDifferentReports_throwsBadRequest() {
        AgencyOrder first = order(report(), AgencyOrderStatus.CONFIRMED);
        AgencyOrder second = order(report(), AgencyOrderStatus.CONFIRMED);
        givenAdminAndWarehouse();
        when(agencyOrderRepository.findAllById(any())).thenReturn(List.of(first, second));

        assertThrows(BadRequestException.class, () -> service.createHandover(
                new CreateHandoverRequest(WAREHOUSE_ID, List.of(first.getOrderId(), second.getOrderId())), admin()));
    }

    @Test
    void createHandover_reportAlreadyHandedOver_throwsConflict() {
        SapReport report = report();
        AgencyOrder order = order(report, AgencyOrderStatus.CONFIRMED);
        givenAdminAndWarehouse();
        when(agencyOrderRepository.findAllById(any())).thenReturn(List.of(order));
        when(warehouseHandoverRepository.existsBySapReport_ReportId(report.getReportId())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createHandover(
                new CreateHandoverRequest(WAREHOUSE_ID, List.of(order.getOrderId())), admin()));
    }

    @Test
    void createHandover_notAManufacturingAdmin_throwsAccessDenied() {
        when(manufacturingAdminRepository.existsById(ADMIN_ID)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> service.createHandover(
                new CreateHandoverRequest(WAREHOUSE_ID, List.of(UUID.randomUUID())), admin()));
    }

    // ---------- helpers ----------

    private void givenAdminAndWarehouse() {
        when(manufacturingAdminRepository.existsById(ADMIN_ID)).thenReturn(true);
        when(warehouseRepository.existsById(WAREHOUSE_ID)).thenReturn(true);
    }

    private SapReport report() {
        SapReport report = new SapReport();
        report.setReportId(UUID.randomUUID());
        return report;
    }

    private AgencyOrder order(SapReport report, AgencyOrderStatus status) {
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

    private AgencyOrderItem orderItem(AgencyOrder order, int quantity) {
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
