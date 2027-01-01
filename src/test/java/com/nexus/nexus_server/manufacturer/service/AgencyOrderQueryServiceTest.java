package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.warehouse.entity.Warehouse;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyOrderQueryServiceTest {

    @Mock private AgencyOrderRepository agencyOrderRepository;
    @Mock private AgencyOrderItemRepository agencyOrderItemRepository;
    @Mock private WarehouseHandoverRepository warehouseHandoverRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private DispatchAllocationService dispatchAllocationService;

    @InjectMocks private AgencyOrderQueryService service;

    @Test
    void listOrders_confirmed_returnsOnlyOrdersThatCanStillBeSent() {
        AgencyOrder free = order();
        AgencyOrder reportAlreadySent = order();
        AgencyOrder alreadyAllocated = order();
        when(agencyOrderRepository.findByStatusOrderByCreatedAtDesc("CONFIRMED"))
                .thenReturn(List.of(free, reportAlreadySent, alreadyAllocated));
        when(warehouseHandoverRepository.findReportIdsAlreadyHandedOver(anyCollection()))
                .thenReturn(List.of(reportAlreadySent.getSapReport().getReportId()));
        when(dispatchAllocationService.findOrderIdsWithAllocation(anyCollection()))
                .thenReturn(Set.of(alreadyAllocated.getOrderId()));
        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(anyCollection()))
                .thenReturn(List.of(item(free, 60)));

        List<AgencyOrderResponse> result = service.listOrders(AgencyOrderStatus.CONFIRMED);

        assertEquals(1, result.size());
        assertEquals(free.getOrderId(), result.get(0).orderId());
        assertEquals(60, result.get(0).items().get(0).requestedQty());
    }

    @Test
    void listOrders_noOrders_returnsEmptyListWithoutLoadingItems() {
        when(agencyOrderRepository.findByStatusOrderByCreatedAtDesc("CONFIRMED")).thenReturn(List.of());

        assertTrue(service.listOrders(AgencyOrderStatus.CONFIRMED).isEmpty());
        verifyNoInteractions(agencyOrderItemRepository, warehouseHandoverRepository);
    }

    @Test
    void listOrders_noStatus_listsEveryOrderWithoutFiltering() {
        AgencyOrder order = order();
        when(agencyOrderRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(order));
        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(anyCollection())).thenReturn(List.of());

        assertEquals(1, service.listOrders(null).size());
        verifyNoInteractions(warehouseHandoverRepository, dispatchAllocationService);
    }

    @Test
    void listWarehouses_returnsActiveWarehousesAsSummaries() {
        Warehouse warehouse = new Warehouse();
        warehouse.setWarehouseId(UUID.randomUUID());
        warehouse.setWarehouseCode("WH-01");
        warehouse.setWarehouseName("Colombo Warehouse");
        warehouse.setAddress("Colombo");
        when(warehouseRepository.findByActiveTrueOrderByWarehouseNameAsc()).thenReturn(List.of(warehouse));

        assertEquals("WH-01", service.listWarehouses().get(0).warehouseCode());
    }

    private AgencyOrder order() {
        SapReport report = new SapReport();
        report.setReportId(UUID.randomUUID());
        report.setFileName("SAP_Report.xlsx");
        Agency agency = new Agency();
        agency.setAgencyId(UUID.randomUUID());
        agency.setAgencyName("Dealer A");
        AgencyOrder order = new AgencyOrder();
        order.setOrderId(UUID.randomUUID());
        order.setSapReport(report);
        order.setAgency(agency);
        order.setStatus(AgencyOrderStatus.CONFIRMED.name());
        return order;
    }

    private AgencyOrderItem item(AgencyOrder order, int quantity) {
        Product product = new Product();
        product.setProductId(UUID.randomUUID());
        product.setProductName("Milk Powder 400g");
        AgencyOrderItem item = new AgencyOrderItem();
        item.setOrderItemId(UUID.randomUUID());
        item.setAgencyOrder(order);
        item.setProduct(product);
        item.setRequestedQty(quantity);
        return item;
    }
}
