package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.shipment.service.ShipmentTripService;
import com.nexus.nexus_server.shipment.service.VehiclePassService;
import com.nexus.nexus_server.warehouse.dto.ConfirmPickupRequest;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationResponse;
import com.nexus.nexus_server.warehouse.dto.PickupItemRequest;
import com.nexus.nexus_server.warehouse.entity.PickupConfirmation;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.PickupConfirmationRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The warehouse supervisor confirms that an agency lorry has loaded and left.
 * One action, four tables: lorry trip, allocation, agency order and the pickup record.
 */
@Service
public class PickupService {

    private final ShipmentTripRepository shipmentTripRepository;
    private final ShipmentTripService shipmentTripService;
    private final VehiclePassService vehiclePassService;
    private final DispatchAllocationService dispatchAllocationService;
    private final AgencyOrderRepository agencyOrderRepository;
    private final PickupConfirmationRepository pickupConfirmationRepository;
    private final WarehouseSupervisorRepository warehouseSupervisorRepository;

    public PickupService(
            ShipmentTripRepository shipmentTripRepository,
            ShipmentTripService shipmentTripService,
            VehiclePassService vehiclePassService,
            DispatchAllocationService dispatchAllocationService,
            AgencyOrderRepository agencyOrderRepository,
            PickupConfirmationRepository pickupConfirmationRepository,
            WarehouseSupervisorRepository warehouseSupervisorRepository
    ) {
        this.shipmentTripRepository = shipmentTripRepository;
        this.shipmentTripService = shipmentTripService;
        this.vehiclePassService = vehiclePassService;
        this.dispatchAllocationService = dispatchAllocationService;
        this.agencyOrderRepository = agencyOrderRepository;
        this.pickupConfirmationRepository = pickupConfirmationRepository;
        this.warehouseSupervisorRepository = warehouseSupervisorRepository;
    }

    /**
     * Confirms the pickup in one transaction:
     * lorry → IN_TRANSIT, allocation → PICKED_UP (with loaded quantities), order → DISPATCHED,
     * and a pickup_confirmation row. Only a supervisor of the allocation's warehouse can do it.
     */
    @Transactional
    public PickupConfirmationResponse confirmPickup(
            UUID shipmentTripId,
            ConfirmPickupRequest request,
            CustomUserDetails user
    ) {
        // pickup_confirmation.confirmed_by must be a warehouse supervisor
        WarehouseSupervisor supervisor = warehouseSupervisorRepository.findById(user.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Only a warehouse supervisor can confirm pickups"));

        ShipmentTrip trip = shipmentTripRepository.findById(shipmentTripId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment trip not found"));
        if (!pickupConfirmationRepository.findByShipmentTripId(shipmentTripId).isEmpty()) {
            throw new ConflictException("Pickup was already confirmed for this lorry");
        }

        // The pass gate check must happen before any allocation, trip or order mutation.
        vehiclePassService.requireVerifiedPass(shipmentTripId);

        // Allocation: checks warehouse, agency acceptance and quantities; returns its order
        UUID orderId = dispatchAllocationService.markPickedUp(
                trip.getDispatchAllocationId(), supervisor.getWarehouseId(), toLoadedQtyMap(request));

        // Lorry: must be SCHEDULED, becomes IN_TRANSIT
        shipmentTripService.markPickedUp(shipmentTripId);

        String orderStatus = markOrderDispatched(orderId);

        PickupConfirmation confirmation = new PickupConfirmation();
        confirmation.setShipmentTripId(shipmentTripId);
        confirmation.setConfirmedBy(supervisor.getUserId());
        if (request != null) {
            confirmation.setSignatureUrl(request.signatureUrl());
            confirmation.setRemarks(request.remarks());
        }
        pickupConfirmationRepository.save(confirmation);

        return new PickupConfirmationResponse(
                confirmation.getPickupConfirmationId(),
                shipmentTripId,
                supervisor.getUserId(),
                ShipmentTripStatus.IN_TRANSIT,
                DispatchAllocationStatus.PICKED_UP,
                orderStatus
        );
    }

    /** The order has left the warehouse; only a HANDED_OVER order moves on. */
    private String markOrderDispatched(UUID orderId) {
        AgencyOrder order = agencyOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Agency order not found"));
        if (AgencyOrderStatus.HANDED_OVER.name().equals(order.getStatus())) {
            order.setStatus(AgencyOrderStatus.DISPATCHED.name());
        }
        return order.getStatus();
    }

    private Map<UUID, Integer> toLoadedQtyMap(ConfirmPickupRequest request) {
        Map<UUID, Integer> loadedQtyByItemId = new HashMap<>();
        if (request == null || request.items() == null) {
            return loadedQtyByItemId;
        }
        for (PickupItemRequest item : request.items()) {
            if (loadedQtyByItemId.put(item.allocationItemId(), item.loadedQty()) != null) {
                throw new BadRequestException("Item " + item.allocationItemId() + " is listed more than once");
            }
        }
        return loadedQtyByItemId;
    }
}
