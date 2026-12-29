
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.manufacturer.dto.request.CreateHandoverRequest;
import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.mapper.HandoverMapper;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.repository.WarehouseRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles warehouse handover operations for the manufacturer.
 */
@Service
public class HandoverService {

    private static final String REFERENCE_PREFIX = "HO-";

    private static final DateTimeFormatter REFERENCE_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final int REFERENCE_SUFFIX_LENGTH = 6;

    private final WarehouseHandoverRepository warehouseHandoverRepository;
    private final WarehouseHandoverItemRepository warehouseHandoverItemRepository;
    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;
    private final WarehouseRepository warehouseRepository;

    public HandoverService(
            WarehouseHandoverRepository warehouseHandoverRepository,
            WarehouseHandoverItemRepository warehouseHandoverItemRepository,
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            ManufacturingAdminRepository manufacturingAdminRepository,
            WarehouseRepository warehouseRepository
    ) {
        this.warehouseHandoverRepository = warehouseHandoverRepository;
        this.warehouseHandoverItemRepository = warehouseHandoverItemRepository;
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
        this.warehouseRepository = warehouseRepository;
    }

    /**
     * Gets all warehouse handovers with their items.
     *
     * Items are fetched in one additional query instead of querying
     * separately for every handover.
     */
    @Transactional(readOnly = true)
    public List<HandoverResponse> getHandovers() {

        List<WarehouseHandover> handovers =
                warehouseHandoverRepository.findAll(
                        Sort.by(Sort.Direction.DESC, "createdAt")
                );

        if (handovers.isEmpty()) {
            return List.of();
        }

        List<UUID> handoverIds = handovers.stream()
                .map(WarehouseHandover::getHandoverId)
                .toList();

        List<WarehouseHandoverItem> allItems =
                warehouseHandoverItemRepository
                        .findByWarehouseHandover_HandoverIdIn(handoverIds);

        Map<UUID, List<WarehouseHandoverItem>> itemsByHandoverId =
                allItems.stream()
                        .collect(Collectors.groupingBy(
                                item -> item.getWarehouseHandover().getHandoverId()
                        ));

        return handovers.stream()
                .map(handover -> HandoverMapper.toResponse(
                        handover,
                        itemsByHandoverId.getOrDefault(
                                handover.getHandoverId(),
                                List.of()
                        )
                ))
                .toList();
    }

    /**
     * Gets one warehouse handover by ID, including all its items.
     */
    @Transactional(readOnly = true)
    public HandoverResponse getHandoverById(UUID handoverId) {

        WarehouseHandover handover = warehouseHandoverRepository
                .findById(handoverId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Handover not found")
                );

        List<WarehouseHandoverItem> items =
                warehouseHandoverItemRepository
                        .findByWarehouseHandover_HandoverIdIn(
                                List.of(handoverId)
                        );

        return HandoverMapper.toResponse(handover, items);
    }

    /**
     * Sends confirmed orders to a warehouse.
     *
     * All orders must come from the same SAP report because the database
     * allows one handover per report.
     *
     * Orders become HANDED_OVER after successful handover creation.
     */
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

        if (warehouseHandoverRepository
                .existsBySapReport_ReportId(report.getReportId())) {

            throw new ConflictException(
                    "The orders of this SAP report were already handed over"
            );
        }

        WarehouseHandover handover = new WarehouseHandover();

        handover.setHandoverReference(newReference());
        handover.setSapReport(report);
        handover.setWarehouseId(request.warehouseId());
        handover.setHandedOverBy(user.getUserId());
        handover.setStatus(HandoverStatus.SENT.name());
        handover.setSentAt(AppTime.now());

        warehouseHandoverRepository.save(handover);

        // Create one handover item for every agency order item.
        List<UUID> orderIds = orders.stream()
                .map(AgencyOrder::getOrderId)
                .toList();

        List<WarehouseHandoverItem> items =
                agencyOrderItemRepository
                        .findByAgencyOrder_OrderIdIn(orderIds)
                        .stream()
                        .map(orderItem -> newHandoverItem(
                                handover,
                                orderItem
                        ))
                        .toList();

        warehouseHandoverItemRepository.saveAll(items);

        // Mark all included orders as HANDED_OVER.
        orders.forEach(order ->
                order.setStatus(AgencyOrderStatus.HANDED_OVER.name())
        );

        return HandoverMapper.toResponse(handover, items);
    }

    /**
     * The warehouse receives a SENT handover.
     *
     * The status becomes RECEIVED, with receiver and received time.
     * Called by the warehouse module.
     */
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

    /**
     * Loads orders and checks whether all requested orders exist.
     * Every order must be CONFIRMED.
     */
    private List<AgencyOrder> loadOrders(List<UUID> requestedIds) {

        Set<UUID> orderIds = new LinkedHashSet<>(requestedIds);

        List<AgencyOrder> orders =
                agencyOrderRepository.findAllById(orderIds);

        if (orders.size() != orderIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more orders were not found"
            );
        }

        for (AgencyOrder order : orders) {

            if (!AgencyOrderStatus.CONFIRMED.name()
                    .equals(order.getStatus())) {

                throw new ConflictException(
                        "Order " + order.getOrderId()
                                + " is " + order.getStatus()
                                + "; only CONFIRMED orders can be handed over"
                );
            }
        }

        return orders;
    }

    /**
     * Checks whether all orders belong to the same SAP report.
     */
    private SapReport requireSameReport(List<AgencyOrder> orders) {

        SapReport report = orders.get(0).getSapReport();

        boolean sameReport = orders.stream()
                .allMatch(order ->
                        order.getSapReport()
                                .getReportId()
                                .equals(report.getReportId())
                );

        if (!sameReport) {
            throw new BadRequestException(
                    "All orders in one handover must come from the same SAP report"
            );
        }

        return report;
    }

    /**
     * Creates a handover item from an agency order item.
     */
    private WarehouseHandoverItem newHandoverItem(
            WarehouseHandover handover,
            AgencyOrderItem orderItem
    ) {

        WarehouseHandoverItem item = new WarehouseHandoverItem();

        item.setWarehouseHandover(handover);
        item.setAgencyOrderItem(orderItem);
        item.setQuantity(orderItem.getRequestedQty());

        return item;
    }

    /**
     * Generates a readable handover reference.
     *
     * Example: HO-20261221-4F9A2C
     */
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
