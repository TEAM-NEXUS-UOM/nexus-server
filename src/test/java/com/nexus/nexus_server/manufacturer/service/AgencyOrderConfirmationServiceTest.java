package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyOrderConfirmationServiceTest {

    @Mock
    private AgencyOrderRepository agencyOrderRepository;

    @Mock
    private AgencyOrderItemRepository agencyOrderItemRepository;

    @InjectMocks
    private AgencyOrderConfirmationService service;

    private final UUID orderId = UUID.randomUUID();

    @Test
    void confirmOrder_draftOrder_confirmsSuccessfully() {

        // Arrange
        AgencyOrder order = createOrder("DRAFT");

        when(agencyOrderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(agencyOrderRepository.save(order))
                .thenReturn(order);

        when(agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(
                List.of(orderId)
        )).thenReturn(List.of());

        // Act
        AgencyOrderResponse response = service.confirmOrder(orderId);

        // Assert
        assertEquals(orderId, response.orderId());
        assertEquals("CONFIRMED", response.status());
        assertEquals("Agency Test", response.agencyName());
        assertEquals("sap-report.xlsx", response.reportFileName());
        assertTrue(response.items().isEmpty());

        assertEquals("CONFIRMED", order.getStatus());

        verify(agencyOrderRepository).findByIdForUpdate(orderId);
        verify(agencyOrderRepository).save(order);
        verify(agencyOrderItemRepository)
                .findByAgencyOrder_OrderIdIn(List.of(orderId));
    }

    @Test
    void confirmOrder_orderNotFound_throwsResourceNotFoundException() {

        // Arrange
        when(agencyOrderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> service.confirmOrder(orderId)
        );

        verify(agencyOrderRepository).findByIdForUpdate(orderId);
        verify(agencyOrderRepository, never()).save(any());
        verifyNoInteractions(agencyOrderItemRepository);
    }

    @Test
    void confirmOrder_alreadyConfirmed_throwsConflictException() {

        // Arrange
        AgencyOrder order = createOrder("CONFIRMED");

        when(agencyOrderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        // Act and Assert
        assertThrows(
                ConflictException.class,
                () -> service.confirmOrder(orderId)
        );

        assertEquals("CONFIRMED", order.getStatus());

        verify(agencyOrderRepository).findByIdForUpdate(orderId);
        verify(agencyOrderRepository, never()).save(any());
        verifyNoInteractions(agencyOrderItemRepository);
    }

    @Test
    void confirmOrder_cancelledOrder_throwsConflictException() {

        // Arrange
        AgencyOrder order = createOrder("CANCELLED");

        when(agencyOrderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        // Act and Assert
        assertThrows(
                ConflictException.class,
                () -> service.confirmOrder(orderId)
        );

        assertEquals("CANCELLED", order.getStatus());

        verify(agencyOrderRepository).findByIdForUpdate(orderId);
        verify(agencyOrderRepository, never()).save(any());
        verifyNoInteractions(agencyOrderItemRepository);
    }

    private AgencyOrder createOrder(String status) {

        SapReport report = new SapReport();
        report.setReportId(UUID.randomUUID());
        report.setFileName("sap-report.xlsx");

        Agency agency = new Agency();
        agency.setAgencyId(UUID.randomUUID());
        agency.setAgencyName("Agency Test");

        AgencyOrder order = new AgencyOrder();
        order.setOrderId(orderId);
        order.setSapReport(report);
        order.setAgency(agency);
        order.setStatus(status);

        return order;
    }
}
