package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderResponse;
import com.nexus.nexus_server.manufacturer.dto.response.WarehouseSummaryResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.mapper.AgencyOrderMapper;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Read-only lists for the manufacturer's "send to warehouse" page: orders to pick and warehouses to send to. */
@Service
@Transactional(readOnly = true)
public class AgencyOrderQueryService {

    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final WarehouseHandoverRepository warehouseHandoverRepository;
    private final WarehouseRepository warehouseRepository;
    private final DispatchAllocationService dispatchAllocationService;

    public AgencyOrderQueryService(
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            WarehouseHandoverRepository warehouseHandoverRepository,
            WarehouseRepository warehouseRepository,
            DispatchAllocationService dispatchAllocationService
    ) {
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.warehouseHandoverRepository = warehouseHandoverRepository;
        this.warehouseRepository = warehouseRepository;
        this.dispatchAllocationService = dispatchAllocationService;
    }

    /**
     * Orders, newest first, optionally of one status. For CONFIRMED only the orders that can
     * really be sent are listed: their SAP report has no handover yet (one handover per report)
     * and they have no dispatch allocation.
     */
    public List<AgencyOrderResponse> listOrders(AgencyOrderStatus status) {
        List<AgencyOrder> orders = (status == null)
                ? agencyOrderRepository.findAllByOrderByCreatedAtDesc()
                : agencyOrderRepository.findByStatusOrderByCreatedAtDesc(status.name());
        if (status == AgencyOrderStatus.CONFIRMED) {
            orders = withoutAlreadyHandledOrders(orders);
        }
        if (orders.isEmpty()) {
            return List.of();
        }

        // All lines in one query, then grouped per order
        Map<UUID, List<AgencyOrderItem>> itemsByOrder = agencyOrderItemRepository
                .findByAgencyOrder_OrderIdIn(orders.stream().map(AgencyOrder::getOrderId).toList())
                .stream()
                .collect(Collectors.groupingBy(item -> item.getAgencyOrder().getOrderId()));

        return orders.stream()
                .map(order -> AgencyOrderMapper.toResponse(order, itemsByOrder.getOrDefault(order.getOrderId(), List.of())))
                .toList();
    }

    /** Active warehouses by name. */
    public List<WarehouseSummaryResponse> listWarehouses() {
        return warehouseRepository.findByActiveTrueOrderByWarehouseNameAsc().stream()
                .map(AgencyOrderMapper::toResponse)
                .toList();
    }

    private List<AgencyOrder> withoutAlreadyHandledOrders(List<AgencyOrder> orders) {
        if (orders.isEmpty()) {
            return orders;
        }
        Set<UUID> reportsWithHandover = Set.copyOf(warehouseHandoverRepository.findReportIdsAlreadyHandedOver(
                orders.stream().map(order -> order.getSapReport().getReportId()).toList()));
        Set<UUID> ordersWithAllocation = dispatchAllocationService.findOrderIdsWithAllocation(
                orders.stream().map(AgencyOrder::getOrderId).toList());

        return orders.stream()
                .filter(order -> !reportsWithHandover.contains(order.getSapReport().getReportId()))
                .filter(order -> !ordersWithAllocation.contains(order.getOrderId()))
                .toList();
    }
}
