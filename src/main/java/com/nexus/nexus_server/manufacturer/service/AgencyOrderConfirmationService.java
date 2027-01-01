package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.response.ConfirmSapReportResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.mapper.AgencyOrderMapper;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AgencyOrderConfirmationService {

    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;

    public AgencyOrderConfirmationService(
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository
    ) {
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
    }

    @Transactional
    public AgencyOrderResponse confirmOrder(UUID orderId) {

        AgencyOrder order = agencyOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agency order not found: " + orderId
                ));

        if (!AgencyOrderStatus.DRAFT.name().equals(order.getStatus())) {
            throw new ConflictException(
                    "Only DRAFT agency orders can be confirmed. Current status: "
                            + order.getStatus()
            );
        }

        order.setStatus(AgencyOrderStatus.CONFIRMED.name());

        AgencyOrder savedOrder = agencyOrderRepository.save(order);

        List<AgencyOrderItem> items = agencyOrderItemRepository
                .findByAgencyOrder_OrderIdIn(List.of(orderId));

        return AgencyOrderMapper.toResponse(savedOrder, items);
    }

    @Transactional
    public ConfirmSapReportResponse confirmEntireReport(UUID reportId) {

        List<AgencyOrder> orders =
                agencyOrderRepository.findBySapReport_ReportId(reportId);

        if (orders.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No agency orders were found for SAP report: " + reportId
            );
        }

        boolean containsNonDraftOrder = orders.stream()
                .anyMatch(order ->
                        !AgencyOrderStatus.DRAFT.name().equals(order.getStatus())
                );

        if (containsNonDraftOrder) {
            throw new ConflictException(
                    "The SAP report cannot be confirmed because one or more agency orders "
                            + "are no longer in DRAFT status."
            );
        }

        orders.forEach(order ->
                order.setStatus(AgencyOrderStatus.CONFIRMED.name())
        );

        agencyOrderRepository.saveAll(orders);

        return new ConfirmSapReportResponse(
                reportId,
                orders.size(),
                AgencyOrderStatus.CONFIRMED.name(),
                "All agency orders in this SAP report were confirmed."
        );
    }
}