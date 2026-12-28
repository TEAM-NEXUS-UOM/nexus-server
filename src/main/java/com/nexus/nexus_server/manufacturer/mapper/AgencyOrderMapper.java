
package com.nexus.nexus_server.manufacturer.mapper;

import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderItemResponse;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.response.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.warehouse.entity.Warehouse;

import java.util.List;

/**
 * Converts orders and warehouses into the manufacturer's response DTOs.
 *
 * Call these methods inside a transaction because some entity relationships
 * may be lazily loaded.
 */
public final class AgencyOrderMapper {

    private AgencyOrderMapper() {
        // Utility class: only static methods, no instances.
    }

    public static AgencyOrderResponse toResponse(
            AgencyOrder order,
            List<AgencyOrderItem> items
    ) {
        return new AgencyOrderResponse(
                order.getOrderId(),
                order.getSapReport().getReportId(),
                order.getSapReport().getFileName(),
                order.getAgency().getAgencyId(),
                order.getAgency().getAgencyName(),
                order.getStatus(),
                order.getCreatedAt(),
                items.stream()
                        .map(AgencyOrderMapper::toItemResponse)
                        .toList()
        );
    }

    public static AgencyOrderItemResponse toItemResponse(
            AgencyOrderItem item
    ) {
        int manufacturerAllocatedQty = item.getManufacturerAllocatedQty() == null
                ? 0
                : item.getManufacturerAllocatedQty();

        String manufacturerAllocationStatus =
                item.getManufacturerAllocationStatus() == null
                        ? "PENDING"
                        : item.getManufacturerAllocationStatus();

        return new AgencyOrderItemResponse(
                item.getOrderItemId(),
                item.getProduct().getProductId(),
                item.getProduct().getProductName(),
                item.getRequestedQty(),
                manufacturerAllocatedQty,
                manufacturerAllocationStatus
        );
    }
    public static WarehouseSummaryResponse toResponse(
            Warehouse warehouse
    ) {
        return new WarehouseSummaryResponse(
                warehouse.getWarehouseId(),
                warehouse.getWarehouseCode(),
                warehouse.getWarehouseName(),
                warehouse.getAddress()
        );
    }
}
