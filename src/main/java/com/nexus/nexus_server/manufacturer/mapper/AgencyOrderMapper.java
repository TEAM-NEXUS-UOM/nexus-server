package com.nexus.nexus_server.manufacturer.mapper;

import com.nexus.nexus_server.manufacturer.dto.AgencyOrderItemResponse;
import com.nexus.nexus_server.manufacturer.dto.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.warehouse.entity.Warehouse;

import java.util.List;

/** Converts orders and warehouses into the manufacturer's list responses. Call it inside a transaction (lazy relations). */
public final class AgencyOrderMapper {

    private AgencyOrderMapper() {
        // Utility class: only static methods, no instances
    }

    public static AgencyOrderResponse toResponse(AgencyOrder order, List<AgencyOrderItem> items) {
        return new AgencyOrderResponse(
                order.getOrderId(),
                order.getSapReport().getReportId(),
                order.getSapReport().getFileName(),
                order.getAgency().getAgencyId(),
                order.getAgency().getAgencyName(),
                order.getStatus(),
                order.getCreatedAt(),
                items.stream().map(AgencyOrderMapper::toItemResponse).toList()
        );
    }

    public static AgencyOrderItemResponse toItemResponse(AgencyOrderItem item) {
        return new AgencyOrderItemResponse(
                item.getOrderItemId(),
                item.getProduct().getProductId(),
                item.getProduct().getProductName(),
                item.getRequestedQty()
        );
    }

    public static WarehouseSummaryResponse toResponse(Warehouse warehouse) {
        return new WarehouseSummaryResponse(
                warehouse.getWarehouseId(),
                warehouse.getWarehouseCode(),
                warehouse.getWarehouseName(),
                warehouse.getAddress()
        );
    }
}
