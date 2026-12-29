package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.manufacturer.dto.response.ReportAllocationPreviewResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerInventoryRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerStockMovementRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReportAllocationService {

    private static final String ORDER_CONFIRMED = "CONFIRMED";

    private static final String PENDING = "PENDING";
    private static final String ALLOCATED = "ALLOCATED";
    private static final String REJECTED = "REJECTED";

    private static final String MOVEMENT_RESERVATION = "RESERVATION";
    private static final String REFERENCE_AGENCY_ORDER_ITEM =
            "AGENCY_ORDER_ITEM";

    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final ManufacturerInventoryRepository inventoryRepository;
    private final ManufacturerStockMovementRepository movementRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;

    public ReportAllocationService(
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            ManufacturerInventoryRepository inventoryRepository,
            ManufacturerStockMovementRepository movementRepository,
            ManufacturingAdminRepository manufacturingAdminRepository
    ) {
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
    }

    /**
     * Read-only allocation preview.
     *
     * Does not update inventory or agency order items.
     */
    @Transactional(readOnly = true)
    public ReportAllocationPreviewResponse preview(
            UUID reportId,
            UUID performedBy
    ) {
        validateAdmin(performedBy);

        List<AgencyOrder> orders =
                agencyOrderRepository.findBySapReport_ReportId(reportId);

        return buildPreview(reportId, orders, false);
    }

    /**
     * Confirms the report-wide allocation.
     *
     * All inventory reservations and item updates happen in one transaction.
     * If any operation fails, the transaction rolls back.
     */
    @Transactional
    public ReportAllocationPreviewResponse confirm(
            UUID reportId,
            UUID performedBy
    ) {
        validateAdmin(performedBy);

        // Lock all orders belonging to this report.
        List<AgencyOrder> orders =
                agencyOrderRepository.findByReportIdForUpdate(reportId);

        if (orders.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No agency orders were found for this SAP report."
            );
        }

        // All orders must be confirmed before allocation.
        for (AgencyOrder order : orders) {
            if (!ORDER_CONFIRMED.equals(order.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "All agency orders must be CONFIRMED before allocation."
                );
            }
        }

        List<UUID> orderIds = orders.stream()
                .map(AgencyOrder::getOrderId)
                .toList();

        // Lock all order items.
        List<AgencyOrderItem> items =
                agencyOrderItemRepository.findByOrderIdsForUpdate(orderIds);

        if (items.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The selected SAP report has no agency order items."
            );
        }

        boolean hasAllocated = items.stream().anyMatch(
                item -> ALLOCATED.equals(
                        item.getManufacturerAllocationStatus()
                )
        );

        boolean hasPending = items.stream().anyMatch(
                item -> PENDING.equals(
                        item.getManufacturerAllocationStatus()
                )
        );

        // Already completed: return existing allocation without reserving again.
        if (hasAllocated && !hasPending) {
            Map<UUID, ManufacturerInventory> inventories =
                    loadInventories(items);

            return calculatePreview(
                    reportId,
                    items,
                    inventories,
                    true
            );
        }

        // Never recalculate a report with a mixture of old and new allocations.
        if (hasAllocated && hasPending) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This report contains previously allocated items and pending items. "
                            + "Refresh the report and resolve its allocation state before continuing."
            );
        }

        // Lock inventory records in a stable product ID order.
        Map<UUID, ManufacturerInventory> inventories =
                lockInventories(items);

        // Calculate the proposed allocation before changing anything.
        ReportAllocationPreviewResponse preview =
                calculatePreview(
                        reportId,
                        items,
                        inventories,
                        false
                );

        Map<UUID, Integer> proposedByItem = new HashMap<>();

        for (ReportAllocationPreviewResponse.ItemAllocationPreview row
                : preview.items()) {

            proposedByItem.put(
                    row.orderItemId(),
                    row.proposedAllocatedQty()
            );
        }

        // Allocating zero would mark items ALLOCATED and block any later allocation.
        if (proposedByItem.values().stream().allMatch(qty -> qty == 0)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No stock is available for this report. Add stock first."
            );
        }

        // Save all pending item allocations and stock reservations.
        for (AgencyOrderItem item : items) {

            String status = item.getManufacturerAllocationStatus();

            // Rejected items are not part of allocation.
            if (REJECTED.equals(status)) {
                continue;
            }

            // Do not change items that are not pending.
            if (!PENDING.equals(status)) {
                continue;
            }

            int allocatedQty = proposedByItem.getOrDefault(
                    item.getOrderItemId(),
                    0
            );

            item.setManufacturerAllocatedQty(allocatedQty);
            item.setManufacturerAllocationStatus(ALLOCATED);

            if (allocatedQty <= 0) {
                continue;
            }

            UUID productId = item.getProduct().getProductId();

            ManufacturerInventory inventory =
                    inventories.get(productId);

            if (inventory == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Manufacturer inventory was not found for product "
                                + productId
                );
            }

            int currentReserved = inventory.getQuantityReserved() == null
                    ? 0
                    : inventory.getQuantityReserved();

            inventory.setQuantityReserved(
                    currentReserved + allocatedQty
            );

            // Record the reservation in stock movement history.
            ManufacturerStockMovement movement =
                    new ManufacturerStockMovement();

            movement.setInventory(inventory);
            movement.setPerformedBy(performedBy);
            movement.setMovementType(MOVEMENT_RESERVATION);
            movement.setQuantity(allocatedQty);
            movement.setReferenceType(
                    REFERENCE_AGENCY_ORDER_ITEM
            );
            movement.setReferenceId(item.getOrderItemId());
            movement.setNote(
                    "Report-wide proportional allocation for SAP report "
                            + reportId
            );

            movementRepository.save(movement);
        }

        agencyOrderItemRepository.saveAll(items);
        // Products without an inventory record are held as null values.
        inventoryRepository.saveAll(
                inventories.values().stream().filter(Objects::nonNull).toList()
        );

        // Return the persisted allocation result.
        return calculatePreview(
                reportId,
                items,
                inventories,
                true
        );
    }

    /**
     * Validate that the authenticated user is a Manufacturing Admin.
     */
    private void validateAdmin(UUID performedBy) {

        if (performedBy == null
                || !manufacturingAdminRepository.existsById(performedBy)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The authenticated user is not a Manufacturing Admin."
            );
        }
    }

    /**
     * Builds the preview using current database information.
     */
    private ReportAllocationPreviewResponse buildPreview(
            UUID reportId,
            List<AgencyOrder> orders,
            boolean alreadyConfirmed
    ) {
        if (orders.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No agency orders were found for this SAP report."
            );
        }

        for (AgencyOrder order : orders) {
            if (!ORDER_CONFIRMED.equals(order.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "All agency orders must be CONFIRMED before allocation."
                );
            }
        }

        List<UUID> orderIds = orders.stream()
                .map(AgencyOrder::getOrderId)
                .toList();

        List<AgencyOrderItem> items =
                agencyOrderItemRepository.findByAgencyOrder_OrderIdIn(orderIds);

        Map<UUID, ManufacturerInventory> inventories =
                loadInventories(items);

        return calculatePreview(
                reportId,
                items,
                inventories,
                alreadyConfirmed
        );
    }

    /**
     * Loads inventory records without locking them.
     * Used by the read-only preview.
     */
    private Map<UUID, ManufacturerInventory> loadInventories(
            List<AgencyOrderItem> items
    ) {
        Map<UUID, ManufacturerInventory> result = new LinkedHashMap<>();

        List<UUID> productIds = items.stream()
                .map(item -> item.getProduct().getProductId())
                .distinct()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();

        for (UUID productId : productIds) {
            result.put(
                    productId,
                    inventoryRepository
                            .findByProduct_ProductId(productId)
                            .orElse(null)
            );
        }

        return result;
    }

    /**
     * Locks all inventory records in stable order.
     */
    private Map<UUID, ManufacturerInventory> lockInventories(
            List<AgencyOrderItem> items
    ) {
        List<UUID> productIds = items.stream()
                .map(item -> item.getProduct().getProductId())
                .distinct()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();

        Map<UUID, ManufacturerInventory> result =
                new LinkedHashMap<>();

        for (UUID productId : productIds) {
            ManufacturerInventory inventory =
                    inventoryRepository.findByProductIdForUpdate(productId)
                            .orElse(null);

            result.put(productId, inventory);
        }

        return result;
    }

    /**
     * Calculates the allocation result for every product and order item.
     */
    private ReportAllocationPreviewResponse calculatePreview(
            UUID reportId,
            List<AgencyOrderItem> items,
            Map<UUID, ManufacturerInventory> inventories,
            boolean alreadyConfirmed
    ) {
        Map<UUID, List<AgencyOrderItem>> itemsByProduct =
                new LinkedHashMap<>();

        for (AgencyOrderItem item : items) {
            UUID productId = item.getProduct().getProductId();

            itemsByProduct.computeIfAbsent(
                    productId,
                    ignored -> new ArrayList<>()
            ).add(item);
        }

        List<ReportAllocationPreviewResponse.ProductAllocationPreview>
                productRows = new ArrayList<>();

        Map<UUID, Integer> proposedByItem = new HashMap<>();

        for (Map.Entry<UUID, List<AgencyOrderItem>> entry
                : itemsByProduct.entrySet()) {

            UUID productId = entry.getKey();
            List<AgencyOrderItem> productItems = entry.getValue();

            int totalPending = 0;
            int existingAllocated = 0;
            int totalRequested = 0;

            for (AgencyOrderItem item : productItems) {

                String status = item.getManufacturerAllocationStatus();

                int requested = item.getRequestedQty() == null
                        ? 0
                        : item.getRequestedQty();

                if (!REJECTED.equals(status)) {
                    totalRequested += requested;
                }

                if (PENDING.equals(status)) {
                    totalPending += requested;

                } else if (ALLOCATED.equals(status)) {

                    int existingQty =
                            item.getManufacturerAllocatedQty() == null
                                    ? 0
                                    : item.getManufacturerAllocatedQty();

                    existingAllocated += existingQty;

                    proposedByItem.put(
                            item.getOrderItemId(),
                            existingQty
                    );

                } else if (REJECTED.equals(status)) {

                    proposedByItem.put(
                            item.getOrderItemId(),
                            0
                    );
                }
            }

            ManufacturerInventory inventory =
                    inventories.get(productId);

            int quantityOnHand = inventory == null
                    || inventory.getQuantityOnHand() == null
                    ? 0
                    : inventory.getQuantityOnHand();

            int quantityReserved = inventory == null
                    || inventory.getQuantityReserved() == null
                    ? 0
                    : inventory.getQuantityReserved();

            int available = Math.max(
                    0,
                    quantityOnHand - quantityReserved
            );

            int allocatedForPending = Math.min(
                    available,
                    totalPending
            );

            // Allocate the available stock proportionally.
            distributeProportionally(
                    productItems,
                    allocatedForPending,
                    proposedByItem
            );

            int proposedTotal =
                    existingAllocated + allocatedForPending;

            // Percentage is based on all non-rejected requested quantities.
            double percentage = totalRequested == 0
                    ? 100.0
                    : Math.min(
                    100.0,
                    proposedTotal * 100.0 / totalRequested
            );

            productRows.add(
                    new ReportAllocationPreviewResponse.ProductAllocationPreview(
                            productId,
                            totalRequested,
                            available,
                            proposedTotal,
                            Math.max(0, totalRequested - proposedTotal),
                            percentage
                    )
            );
        }

        List<ReportAllocationPreviewResponse.ItemAllocationPreview>
                itemRows = new ArrayList<>();

        for (AgencyOrderItem item : items) {

            int requested = item.getRequestedQty() == null
                    ? 0
                    : item.getRequestedQty();

            int allocated = proposedByItem.getOrDefault(
                    item.getOrderItemId(),
                    0
            );

            itemRows.add(
                    new ReportAllocationPreviewResponse.ItemAllocationPreview(
                            item.getAgencyOrder().getOrderId(),
                            item.getOrderItemId(),
                            item.getProduct().getProductId(),
                            requested,
                            allocated,
                            Math.max(0, requested - allocated),
                            item.getManufacturerAllocationStatus()
                    )
            );
        }

        return new ReportAllocationPreviewResponse(
                reportId,
                alreadyConfirmed,
                productRows,
                itemRows
        );
    }

    /**
     * Largest-remainder proportional allocation.
     *
     * 1. Calculate each agency's proportional share.
     * 2. Round each share down.
     * 3. Distribute remaining units by largest fractional remainder.
     * 4. Never allocate more than requested or available stock.
     */
    private void distributeProportionally(
            List<AgencyOrderItem> items,
            int availableToAllocate,
            Map<UUID, Integer> result
    ) {
        List<AgencyOrderItem> pendingItems = items.stream()
                .filter(item -> PENDING.equals(
                        item.getManufacturerAllocationStatus()
                ))
                .sorted(
                        Comparator.comparing(
                                item -> item.getOrderItemId().toString()
                        )
                )
                .toList();

        int totalDemand = pendingItems.stream()
                .mapToInt(item -> item.getRequestedQty() == null
                        ? 0
                        : item.getRequestedQty())
                .sum();

        if (totalDemand <= 0 || availableToAllocate <= 0) {
            pendingItems.forEach(item ->
                    result.put(item.getOrderItemId(), 0)
            );
            return;
        }

        int target = Math.min(
                availableToAllocate,
                totalDemand
        );

        int floorTotal = 0;

        Map<UUID, Long> remainders = new HashMap<>();

        for (AgencyOrderItem item : pendingItems) {

            int requested = item.getRequestedQty() == null
                    ? 0
                    : item.getRequestedQty();

            long numerator = (long) target * requested;

            int floorShare = (int) (numerator / totalDemand);

            long remainder = numerator % totalDemand;

            floorShare = Math.min(
                    floorShare,
                    requested
            );

            result.put(
                    item.getOrderItemId(),
                    floorShare
            );

            remainders.put(
                    item.getOrderItemId(),
                    remainder
            );

            floorTotal += floorShare;
        }

        int remaining = target - floorTotal;

        List<AgencyOrderItem> remainderOrder =
                new ArrayList<>(pendingItems);

        remainderOrder.sort(
                Comparator
                        .<AgencyOrderItem>comparingLong(
                                item -> remainders.getOrDefault(
                                        item.getOrderItemId(),
                                        0L
                                )
                        )
                        .reversed()
                        .thenComparing(
                                item -> item.getOrderItemId().toString()
                        )
        );

        for (AgencyOrderItem item : remainderOrder) {

            if (remaining <= 0) {
                break;
            }

            int current = result.getOrDefault(
                    item.getOrderItemId(),
                    0
            );

            int requested = item.getRequestedQty() == null
                    ? 0
                    : item.getRequestedQty();

            if (current < requested) {
                result.put(
                        item.getOrderItemId(),
                        current + 1
                );

                remaining--;
            }
        }
    }
}