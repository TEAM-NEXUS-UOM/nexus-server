
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.dto.request.CreateHandoverRequest;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.mapper.HandoverMapper;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerInventoryRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerStockMovementRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class HandoverService {

    private static final String REFERENCE_PREFIX = "HO-";
    private static final DateTimeFormatter REFERENCE_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int REFERENCE_SUFFIX_LENGTH = 6;
    private static final String MOVEMENT_STOCK_OUT = "STOCK_OUT";
    private static final String REFERENCE_HANDOVER = "HANDOVER";

    private final WarehouseHandoverRepository warehouseHandoverRepository;
    private final WarehouseHandoverItemRepository warehouseHandoverItemRepository;
    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;
    private final WarehouseRepository warehouseRepository;
    private final ManufacturerInventoryRepository inventoryRepository;
    private final ManufacturerStockMovementRepository movementRepository;

    public HandoverService(
            WarehouseHandoverRepository warehouseHandoverRepository,
            WarehouseHandoverItemRepository warehouseHandoverItemRepository,
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            ManufacturingAdminRepository manufacturingAdminRepository,
            WarehouseRepository warehouseRepository,
            ManufacturerInventoryRepository inventoryRepository,
            ManufacturerStockMovementRepository movementRepository
    ) {
        this.warehouseHandoverRepository = warehouseHandoverRepository;
        this.warehouseHandoverItemRepository = warehouseHandoverItemRepository;
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
        this.warehouseRepository = warehouseRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
    }

    // Send only manufacturer-approved product lines to the warehouse.
    @Transactional
    public HandoverResponse createHandover(
            CreateHandoverRequest request,
            CustomUserDetails user
    ) {
        if (!manufacturingAdminRepository.existsById(user.getUserId())) {
            throw new AccessDeniedException(
                    "Only a manufacturing admin can send handovers"
            );
        }

        if (!warehouseRepository.existsById(request.warehouseId())) {
            throw new ResourceNotFoundException("Warehouse not found");
        }

        List<AgencyOrder> orders = loadOrders(request.orderIds());

        SapReport report = requireSameReport(orders);

        // Lock every order belonging to this SAP report.
        List<AgencyOrder> reportOrders =
                agencyOrderRepository.findByReportIdForUpdate(
                        report.getReportId()
                );

        // Every CONFIRMED order for this report must be included.
        Set<UUID> requestedOrderIds = orders.stream()
                .map(AgencyOrder::getOrderId)
                .collect(java.util.stream.Collectors.toSet());

        Set<UUID> confirmedOrderIds = reportOrders.stream()
                .filter(order ->
                        AgencyOrderStatus.CONFIRMED.name().equals(
                                order.getStatus()
                        )
                )
                .map(AgencyOrder::getOrderId)
                .collect(java.util.stream.Collectors.toSet());

        if (!requestedOrderIds.equals(confirmedOrderIds)) {
            throw new ConflictException(
                    "All CONFIRMED orders belonging to this SAP report "
                            + "must be included in one handover"
            );
        }

        if (warehouseHandoverRepository.existsBySapReport_ReportId(
                report.getReportId()
        )) {
            throw new ConflictException(
                    "The orders of this SAP report were already handed over"
            );
        }

        List<UUID> orderIds = orders.stream()
                .map(AgencyOrder::getOrderId)
                .toList();

        // Include only lines approved by the manufacturer.
        List<AgencyOrderItem> allocatedItems = agencyOrderItemRepository
                .findByAgencyOrder_OrderIdIn(orderIds)
                .stream()
                .filter(orderItem ->
                        "ALLOCATED".equals(
                                orderItem.getManufacturerAllocationStatus()
                        )
                                && orderItem.getManufacturerAllocatedQty() != null
                                && orderItem.getManufacturerAllocatedQty() > 0
                )
                .toList();

        if (allocatedItems.isEmpty()) {
            throw new ConflictException(
                    "No allocated product lines are available for handover"
            );
        }

        // One total per product, in the same lock order as report allocation.
        Map<UUID, Integer> quantityByProduct =
                new TreeMap<>(Comparator.comparing(UUID::toString));

        allocatedItems.forEach(orderItem -> quantityByProduct.merge(
                orderItem.getProduct().getProductId(),
                orderItem.getManufacturerAllocatedQty(),
                Integer::sum
        ));

        // Lock and check every product before changing any stock.
        Map<UUID, ManufacturerInventory> inventories =
                lockSufficientStock(quantityByProduct);

        WarehouseHandover handover = new WarehouseHandover();
        handover.setHandoverReference(newReference());
        handover.setSapReport(report);
        handover.setWarehouseId(request.warehouseId());
        handover.setHandedOverBy(user.getUserId());
        handover.setStatus(HandoverStatus.SENT.name());
        handover.setSentAt(AppTime.now());

        warehouseHandoverRepository.save(handover);

        // Create handover records using manufacturer-approved quantities.
        List<WarehouseHandoverItem> items = allocatedItems.stream()
                .map(orderItem -> newHandoverItem(handover, orderItem))
                .toList();

        warehouseHandoverItemRepository.saveAll(items);

        deductStock(handover, quantityByProduct, inventories, user.getUserId());

        // Mark all confirmed report orders as handed over.
        orders.forEach(order ->
                order.setStatus(AgencyOrderStatus.HANDED_OVER.name())
        );

        return HandoverMapper.toResponse(handover, items);
    }

    // Receive a SENT handover at the selected warehouse.
    @Transactional
    public HandoverResponse markReceived(
            UUID handoverId,
            UUID warehouseId,
            UUID receivedBy
    ) {
        WarehouseHandover handover = warehouseHandoverRepository
                .findById(handoverId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Handover not found")
                );

        if (!warehouseId.equals(handover.getWarehouseId())) {
            throw new AccessDeniedException(
                    "This handover was sent to another warehouse"
            );
        }

        if (!HandoverStatus.SENT.name().equals(handover.getStatus())) {
            throw new ConflictException(
                    "Handover is " + handover.getStatus()
                            + "; only SENT handovers can be received"
            );
        }

        handover.setStatus(HandoverStatus.RECEIVED.name());
        handover.setReceivedBy(receivedBy);
        handover.setReceivedAt(AppTime.now());

        List<WarehouseHandoverItem> items =
                warehouseHandoverItemRepository
                        .findByWarehouseHandover_HandoverIdIn(
                                List.of(handoverId)
                        );

        return HandoverMapper.toResponse(handover, items);
    }

    // Load unique orders and verify that each order is CONFIRMED.
    private List<AgencyOrder> loadOrders(List<UUID> requestedIds) {
        Set<UUID> orderIds = new LinkedHashSet<>(requestedIds);

        if (orderIds.isEmpty()) {
            throw new BadRequestException(
                    "At least one agency order is required"
            );
        }

        List<AgencyOrder> orders =
                agencyOrderRepository.findAllById(orderIds);

        if (orders.size() != orderIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more orders were not found"
            );
        }

        for (AgencyOrder order : orders) {
            if (!AgencyOrderStatus.CONFIRMED.name().equals(
                    order.getStatus()
            )) {
                throw new ConflictException(
                        "Order " + order.getOrderId()
                                + " is " + order.getStatus()
                                + "; only CONFIRMED orders can be handed over"
                );
            }
        }

        return orders;
    }

    // All orders in one handover must belong to the same SAP report.
    private SapReport requireSameReport(List<AgencyOrder> orders) {
        SapReport report = orders.get(0).getSapReport();

        boolean sameReport = orders.stream()
                .allMatch(order ->
                        order.getSapReport().getReportId()
                                .equals(report.getReportId())
                );

        if (!sameReport) {
            throw new BadRequestException(
                    "All orders in one handover must come from the same SAP report"
            );
        }

        return report;
    }

    // Lock each product's inventory and confirm it covers the handover.
    private Map<UUID, ManufacturerInventory> lockSufficientStock(
            Map<UUID, Integer> quantityByProduct
    ) {
        Map<UUID, ManufacturerInventory> inventories = new LinkedHashMap<>();

        quantityByProduct.forEach((productId, quantity) -> {
            ManufacturerInventory inventory = inventoryRepository
                    .findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new ConflictException(
                            "Manufacturer inventory was not found for product "
                                    + productId
                    ));

            if (inventory.getQuantityOnHand() < quantity) {
                throw new ConflictException(
                        "Insufficient stock on hand for product " + productId
                );
            }

            if (inventory.getQuantityReserved() < quantity) {
                throw new ConflictException(
                        "Insufficient reserved stock for product " + productId
                );
            }

            inventories.put(productId, inventory);
        });

        return inventories;
    }

    // Remove the handed-over goods from stock and record the movement.
    private void deductStock(
            WarehouseHandover handover,
            Map<UUID, Integer> quantityByProduct,
            Map<UUID, ManufacturerInventory> inventories,
            UUID performedBy
    ) {
        quantityByProduct.forEach((productId, quantity) -> {
            ManufacturerInventory inventory = inventories.get(productId);

            inventory.setQuantityOnHand(
                    inventory.getQuantityOnHand() - quantity
            );

            inventory.setQuantityReserved(
                    inventory.getQuantityReserved() - quantity
            );

            ManufacturerStockMovement movement =
                    new ManufacturerStockMovement();

            movement.setInventory(inventory);
            movement.setPerformedBy(performedBy);
            movement.setMovementType(MOVEMENT_STOCK_OUT);
            movement.setQuantity(quantity);
            movement.setReferenceType(REFERENCE_HANDOVER);
            movement.setReferenceId(handover.getHandoverId());
            movement.setNote(
                    "Handed over to warehouse, reference "
                            + handover.getHandoverReference()
            );

            movementRepository.save(movement);
        });

        inventoryRepository.saveAll(inventories.values());
    }

    // Create one handover item using the manufacturer-approved quantity.
    private WarehouseHandoverItem newHandoverItem(
            WarehouseHandover handover,
            AgencyOrderItem orderItem
    ) {
        WarehouseHandoverItem item = new WarehouseHandoverItem();

        item.setWarehouseHandover(handover);
        item.setAgencyOrderItem(orderItem);
        item.setQuantity(orderItem.getManufacturerAllocatedQty());

        return item;
    }

    // Generate a readable reference such as HO-20261228-4F9A2C.
    private String newReference() {
        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, REFERENCE_SUFFIX_LENGTH)
                .toUpperCase();

        return REFERENCE_PREFIX
                + AppTime.today().format(REFERENCE_DATE)
                + "-"
                + suffix;
    }
}
