package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Records on an agency order how much the warehouse set aside. */
@Service
public class OrderAllocationService {

    private final AgencyOrderRepository agencyOrderRepository;
    private final WarehouseHandoverRepository warehouseHandoverRepository;
    private final WarehouseHandoverItemRepository warehouseHandoverItemRepository;

    public OrderAllocationService(
            AgencyOrderRepository agencyOrderRepository,
            WarehouseHandoverRepository warehouseHandoverRepository,
            WarehouseHandoverItemRepository warehouseHandoverItemRepository
    ) {
        this.agencyOrderRepository = agencyOrderRepository;
        this.warehouseHandoverRepository = warehouseHandoverRepository;
        this.warehouseHandoverItemRepository = warehouseHandoverItemRepository;
    }

    /**
     * Saves the allocated quantity on each order line. The handover must be RECEIVED and the lines
     * must be part of it. Called by the warehouse module (WarehouseFlowService).
     *
     * @param qtyByOrderItemId allocated quantity per order line
     */
    @Transactional
    public void recordAllocatedQuantities(
            UUID handoverId,
            UUID orderId,
            UUID agencyId,
            Map<UUID, Integer> qtyByOrderItemId
    ) {
        requireReceivedHandover(handoverId);
        requireHandedOverOrder(orderId, agencyId);

        // This order's lines that were really sent in the handover
        List<WarehouseHandoverItem> handoverItems =
                warehouseHandoverItemRepository.findByWarehouseHandover_HandoverIdIn(List.of(handoverId));
        Map<UUID, WarehouseHandoverItem> handoverItemByOrderItemId = handoverItems.stream()
                .filter(item -> orderId.equals(item.getAgencyOrderItem().getAgencyOrder().getOrderId()))
                .collect(Collectors.toMap(item -> item.getAgencyOrderItem().getOrderItemId(), Function.identity()));

        qtyByOrderItemId.forEach((orderItemId, allocatedQty) -> {
            WarehouseHandoverItem handoverItem = handoverItemByOrderItemId.get(orderItemId);
            if (handoverItem == null) {
                throw new BadRequestException("Item " + orderItemId + " is not part of this order and handover");
            }
            AgencyOrderItem orderItem = handoverItem.getAgencyOrderItem();
            int maxQty = Math.min(handoverItem.getQuantity(), orderItem.getRequestedQty());
            if (allocatedQty > maxQty) {
                throw new BadRequestException(
                        "Allocated quantity " + allocatedQty + " is more than the available quantity " + maxQty);
            }
            orderItem.setAllocatedQty(allocatedQty);
        });
    }

    private void requireReceivedHandover(UUID handoverId) {
        WarehouseHandover handover = warehouseHandoverRepository.findById(handoverId)
                .orElseThrow(() -> new ResourceNotFoundException("Handover not found"));
        if (!HandoverStatus.RECEIVED.name().equals(handover.getStatus())) {
            throw new ConflictException("Handover is " + handover.getStatus()
                    + "; goods can only be set aside after it is RECEIVED");
        }
    }

    private void requireHandedOverOrder(UUID orderId, UUID agencyId) {
        AgencyOrder order = agencyOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!agencyId.equals(order.getAgency().getAgencyId())) {
            throw new BadRequestException("The order belongs to another agency");
        }
        if (!AgencyOrderStatus.HANDED_OVER.name().equals(order.getStatus())
                && !AgencyOrderStatus.CONFIRMED.name().equals(order.getStatus())) {
            throw new ConflictException("Order is " + order.getStatus() + " and cannot be allocated");
        }
    }
}
