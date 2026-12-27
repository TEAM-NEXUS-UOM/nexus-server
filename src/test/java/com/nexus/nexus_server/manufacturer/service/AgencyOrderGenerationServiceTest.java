
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.response.GenerateAgencyOrdersResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.SapReportItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.SapReportRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.security.CustomUserDetails;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyOrderGenerationServiceTest {

    @Mock
    private SapReportRepository sapReportRepository;

    @Mock
    private AgencyOrderRepository agencyOrderRepository;

    @Mock
    private AgencyOrderItemRepository agencyOrderItemRepository;

    @Mock
    private CustomUserDetails user;

    @InjectMocks
    private AgencyOrderGenerationService service;

    private final UUID reportId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @Test
    void generateOrders_multipleAgencies_createsOneDraftOrderPerAgency() {

        SapReport report = reportWithItems();

        when(sapReportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        when(agencyOrderRepository.findBySapReport_ReportId(reportId))
                .thenReturn(List.of());

        when(user.getUserId()).thenReturn(userId);

        when(agencyOrderRepository.save(any(AgencyOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GenerateAgencyOrdersResponse response =
                service.generateOrders(reportId, user);

        assertEquals(reportId, response.reportId());
        assertEquals(2, response.generatedOrders());
        assertEquals(3, response.generatedItems());
        assertEquals("DRAFT", response.status());

        ArgumentCaptor<AgencyOrder> orderCaptor =
                ArgumentCaptor.forClass(AgencyOrder.class);

        verify(agencyOrderRepository, times(2))
                .save(orderCaptor.capture());

        List<AgencyOrder> savedOrders = orderCaptor.getAllValues();

        assertEquals("DRAFT", savedOrders.get(0).getStatus());
        assertEquals("DRAFT", savedOrders.get(1).getStatus());

        assertEquals(userId, savedOrders.get(0).getCreatedBy());
        assertEquals(userId, savedOrders.get(1).getCreatedBy());

        assertNotNull(savedOrders.get(0).getAgency());
        assertNotNull(savedOrders.get(1).getAgency());

        assertNotEquals(
                savedOrders.get(0).getAgency().getAgencyId(),
                savedOrders.get(1).getAgency().getAgencyId()
        );

        verify(agencyOrderItemRepository).saveAll(anyIterable());
    }

    @Test
    void generateOrders_multipleProducts_createsCorrectOrderItems() {

        SapReport report = reportWithItems();

        when(sapReportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        when(agencyOrderRepository.findBySapReport_ReportId(reportId))
                .thenReturn(List.of());

        when(user.getUserId()).thenReturn(userId);

        when(agencyOrderRepository.save(any(AgencyOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<Iterable<AgencyOrderItem>> itemsCaptor =
                ArgumentCaptor.forClass(Iterable.class);

        service.generateOrders(reportId, user);

        verify(agencyOrderItemRepository)
                .saveAll(itemsCaptor.capture());

        List<AgencyOrderItem> savedItems = new ArrayList<>();

        itemsCaptor.getValue().forEach(savedItems::add);

        assertEquals(3, savedItems.size());

        assertEquals(50, savedItems.get(0).getRequestedQty());
        assertEquals(30, savedItems.get(1).getRequestedQty());
        assertEquals(20, savedItems.get(2).getRequestedQty());

        for (AgencyOrderItem item : savedItems) {
            assertNotNull(item.getAgencyOrder());
            assertNotNull(item.getProduct());

            // Warehouse allocation must remain untouched.
            assertEquals(0, item.getAllocatedQty());
        }
    }

    @Test
    void generateOrders_reportNotFound_throwsResourceNotFound() {

        when(sapReportRepository.findById(reportId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.generateOrders(reportId, user)
        );

        verifyNoInteractions(agencyOrderRepository);
        verifyNoInteractions(agencyOrderItemRepository);
    }

    @Test
    void generateOrders_emptyReport_throwsConflict() {

        SapReport report = new SapReport();
        report.setReportId(reportId);
        report.setItems(new ArrayList<>());

        when(sapReportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        assertThrows(
                ConflictException.class,
                () -> service.generateOrders(reportId, user)
        );

        verifyNoInteractions(agencyOrderItemRepository);
        verify(agencyOrderRepository, never())
                .save(any(AgencyOrder.class));
    }

    @Test
    void generateOrders_alreadyGenerated_throwsConflict() {

        SapReport report = reportWithItems();

        when(sapReportRepository.findById(reportId))
                .thenReturn(Optional.of(report));

        when(agencyOrderRepository.findBySapReport_ReportId(reportId))
                .thenReturn(List.of(new AgencyOrder()));

        assertThrows(
                ConflictException.class,
                () -> service.generateOrders(reportId, user)
        );

        verify(agencyOrderRepository, never())
                .save(any(AgencyOrder.class));

        verifyNoInteractions(agencyOrderItemRepository);
    }

    private SapReport reportWithItems() {

        SapReport report = new SapReport();
        report.setReportId(reportId);

        Agency agencyA = new Agency();
        agencyA.setAgencyId(UUID.randomUUID());
        agencyA.setAgencyName("Agency A");

        Agency agencyB = new Agency();
        agencyB.setAgencyId(UUID.randomUUID());
        agencyB.setAgencyName("Agency B");

        Product productA = new Product();
        productA.setProductId(UUID.randomUUID());
        productA.setProductName("Product A");

        Product productB = new Product();
        productB.setProductId(UUID.randomUUID());
        productB.setProductName("Product B");

        SapReportItem item1 = reportItem(agencyA, productA, 50);
        SapReportItem item2 = reportItem(agencyA, productB, 30);
        SapReportItem item3 = reportItem(agencyB, productA, 20);

        report.setItems(new ArrayList<>(List.of(item1, item2, item3)));

        return report;
    }

    private SapReportItem reportItem(
            Agency agency,
            Product product,
            int quantity
    ) {
        SapReportItem item = new SapReportItem();
        item.setAgency(agency);
        item.setProduct(product);
        item.setQuantity(quantity);
        return item;
    }
}
