package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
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

        // Lock the order while checking and changing its status.
        AgencyOrder order = agencyOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agency order not found: " + orderId
                ));

        // Only DRAFT orders can be confirmed.
        if (!AgencyOrderStatus.DRAFT.name().equals(order.getStatus())) {
            throw new ConflictException(
                    "Only DRAFT agency orders can be confirmed. Current status: "
                            + order.getStatus()
            );
        }

        // Change the order status to CONFIRMED.
        order.setStatus(AgencyOrderStatus.CONFIRMED.name());

        AgencyOrder savedOrder = agencyOrderRepository.save(order);

        // Load the items required for the response DTO.
        var orderItems = agencyOrderItemRepository
                .findByAgencyOrder_OrderIdIn(List.of(orderId));

        return AgencyOrderMapper.toResponse(savedOrder, orderItems);
    }
}
