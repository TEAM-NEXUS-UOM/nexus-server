package com.nexus.nexus_server.manufacturer.mapper;

import com.nexus.nexus_server.manufacturer.dto.response.HandoverItemResponse;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;

import java.util.List;

/** Converts handover entities into API responses. Call it inside a transaction (lazy relations). */
public final class HandoverMapper {

    private HandoverMapper() {
        // Utility class: only static methods, no instances
    }

    public static HandoverResponse toResponse(WarehouseHandover handover, List<WarehouseHandoverItem> items) {
        return new HandoverResponse(
                handover.getHandoverId(),
                handover.getHandoverReference(),
                handover.getSapReport().getReportId(),
                handover.getWarehouseId(),
                handover.getStatus(),
                handover.getSentAt(),
                handover.getReceivedAt(),
                items.stream().map(HandoverMapper::toItemResponse).toList()
        );
    }

    public static HandoverItemResponse toItemResponse(WarehouseHandoverItem item) {
        AgencyOrderItem orderItem = item.getAgencyOrderItem();
        AgencyOrder order = orderItem.getAgencyOrder();
        return new HandoverItemResponse(
                item.getHandoverItemId(),
                orderItem.getOrderItemId(),
                order.getOrderId(),
                order.getAgency().getAgencyId(),
                order.getAgency().getAgencyName(),
                orderItem.getProduct().getProductId(),
                orderItem.getProduct().getProductName(),
                item.getQuantity()
        );
    }
}
