package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.enums.ShipmentTripStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripItemResponse;
import com.nexus.nexus_server.warehouse.dto.WarehouseShipmentTripResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocationItem;
import com.nexus.nexus_server.warehouse.mapper.WarehouseTripMapper;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The agency lorries coming to this warehouse: what the supervisor sees before confirming a pickup. */
@Service
@Transactional(readOnly = true)
public class WarehouseTripService {

    private final ShipmentTripRepository shipmentTripRepository;
    private final DispatchAllocationRepository dispatchAllocationRepository;
    private final DispatchAllocationItemRepository dispatchAllocationItemRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final AgencyRepository agencyRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final AgentRepository agentRepository;
    private final WarehouseContextService warehouseContextService;
    private final DispatchScheduleRepository dispatchScheduleRepository;

    public WarehouseTripService(
            ShipmentTripRepository shipmentTripRepository,
            DispatchAllocationRepository dispatchAllocationRepository,
            DispatchAllocationItemRepository dispatchAllocationItemRepository,
            AgencyOrderItemRepository agencyOrderItemRepository,
            AgencyRepository agencyRepository,
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            AgentRepository agentRepository,
            WarehouseContextService warehouseContextService,
            DispatchScheduleRepository dispatchScheduleRepository
    ) {
        this.shipmentTripRepository = shipmentTripRepository;
        this.dispatchAllocationRepository = dispatchAllocationRepository;
        this.dispatchAllocationItemRepository = dispatchAllocationItemRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.agencyRepository = agencyRepository;
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.agentRepository = agentRepository;
        this.warehouseContextService = warehouseContextService;
        this.dispatchScheduleRepository = dispatchScheduleRepository;
    }

    /** Trips for the user's own warehouse, soonest pickup first; optionally only one status (e.g. SCHEDULED). */
    public List<WarehouseShipmentTripResponse> listTrips(ShipmentTripStatus status, CustomUserDetails user) {
        UUID warehouseId = warehouseContextService.getWarehouseId(user);
        List<ShipmentTrip> trips = (status == null)
                ? shipmentTripRepository.findAllOfWarehouse(warehouseId)
                : shipmentTripRepository.findAllOfWarehouseByStatus(warehouseId, status);
        if (trips.isEmpty()) {
            return List.of();
        }
        // Supervisors see only trips assigned to their user account; admins see all warehouse trips.
        boolean supervisor = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_SUPERVISOR"));
        if (supervisor) {
            trips = trips.stream().filter(trip -> dispatchAllocationRepository.findById(trip.getDispatchAllocationId())
                    .flatMap(allocation -> dispatchScheduleRepository.findById(allocation.getScheduleId()))
                    .map(schedule -> user.getUserId().equals(schedule.getSupervisorId())).orElse(false)).toList();
        }
        if (trips.isEmpty()) return List.of();

        // Load the related rows once per table, not once per trip
        List<UUID> allocationIds = trips.stream().map(ShipmentTrip::getDispatchAllocationId).toList();
        Map<UUID, DispatchAllocation> allocationById = byId(
                dispatchAllocationRepository.findAllById(allocationIds), DispatchAllocation::getDispatchAllocationId);
        Map<UUID, Agency> agencyById = byId(
                agencyRepository.findAllById(allocationById.values().stream().map(DispatchAllocation::getAgencyId).distinct().toList()),
                Agency::getAgencyId);
        Map<UUID, Vehicle> vehicleById = byId(
                vehicleRepository.findAllById(trips.stream().map(ShipmentTrip::getVehicleId).distinct().toList()),
                Vehicle::getVehicleId);
        Map<UUID, Driver> driverById = byId(
                driverRepository.findAllById(trips.stream().map(ShipmentTrip::getDriverId).distinct().toList()),
                Driver::getDriverId);
        Map<UUID, Agent> agentById = byId(
                agentRepository.findAllById(trips.stream().map(ShipmentTrip::getAgentId).filter(Objects::nonNull).distinct().toList()),
                Agent::getUserId);
        Map<UUID, List<WarehouseShipmentTripItemResponse>> itemsByAllocation = loadItems(allocationIds);

        return trips.stream()
                .map(trip -> {
                    DispatchAllocation allocation = allocationById.get(trip.getDispatchAllocationId());
                    return WarehouseTripMapper.toResponse(
                            trip,
                            allocation,
                            agencyById.get(allocation.getAgencyId()).getAgencyName(),
                            vehicleById.get(trip.getVehicleId()),
                            driverById.get(trip.getDriverId()),
                            agentName(agentById.get(trip.getAgentId())),
                            itemsByAllocation.getOrDefault(allocation.getDispatchAllocationId(), List.of()));
                })
                .toList();
    }

    private Map<UUID, List<WarehouseShipmentTripItemResponse>> loadItems(List<UUID> allocationIds) {
        List<DispatchAllocationItem> items = dispatchAllocationItemRepository.findByDispatchAllocationIdIn(allocationIds);
        Map<UUID, AgencyOrderItem> orderItemById = byId(
                agencyOrderItemRepository.findAllById(items.stream().map(DispatchAllocationItem::getOrderItemId).toList()),
                AgencyOrderItem::getOrderItemId);

        return items.stream().collect(Collectors.groupingBy(
                DispatchAllocationItem::getDispatchAllocationId,
                Collectors.mapping(item -> {
                    AgencyOrderItem orderItem = orderItemById.get(item.getOrderItemId());
                    return new WarehouseShipmentTripItemResponse(
                            item.getAllocationItemId(),
                            orderItem.getProduct().getProductId(),
                            orderItem.getProduct().getProductName(),
                            item.getAllocatedQty(),
                            item.getLoadedQty());
                }, Collectors.toList())));
    }

    private static String agentName(Agent agent) {
        return agent == null ? null : agent.getUser().getFullName();
    }

    private static <T> Map<UUID, T> byId(List<T> rows, Function<T, UUID> idOf) {
        return rows.stream().collect(Collectors.toMap(idOf, Function.identity()));
    }
}
