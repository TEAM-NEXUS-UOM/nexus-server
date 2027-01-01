package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.manufacturer.dto.response.HandoverResponse;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandover;
import com.nexus.nexus_server.manufacturer.entity.WarehouseHandoverItem;
import com.nexus.nexus_server.manufacturer.enums.HandoverStatus;
import com.nexus.nexus_server.manufacturer.mapper.HandoverMapper;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverItemRepository;
import com.nexus.nexus_server.manufacturer.repository.WarehouseHandoverRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** What the manufacturer has sent to the logged-in user's warehouse. */
@Service
public class IncomingHandoverService {

    private final WarehouseHandoverRepository warehouseHandoverRepository;
    private final WarehouseHandoverItemRepository warehouseHandoverItemRepository;
    private final WarehouseContextService warehouseContextService;

    public IncomingHandoverService(
            WarehouseHandoverRepository warehouseHandoverRepository,
            WarehouseHandoverItemRepository warehouseHandoverItemRepository,
            WarehouseContextService warehouseContextService
    ) {
        this.warehouseHandoverRepository = warehouseHandoverRepository;
        this.warehouseHandoverItemRepository = warehouseHandoverItemRepository;
        this.warehouseContextService = warehouseContextService;
    }

    /** Handovers to my warehouse, newest first; optionally only one status (e.g. SENT = waiting). */
    @Transactional(readOnly = true)
    public List<HandoverResponse> listHandovers(HandoverStatus status, CustomUserDetails user) {
        UUID warehouseId = warehouseContextService.getWarehouseId(user);
        List<WarehouseHandover> handovers = (status == null)
                ? warehouseHandoverRepository.findByWarehouseIdOrderBySentAtDesc(warehouseId)
                : warehouseHandoverRepository.findByWarehouseIdAndStatusOrderBySentAtDesc(warehouseId, status.name());
        if (handovers.isEmpty()) {
            return List.of();
        }

        // All items in one query, then grouped per handover
        Map<UUID, List<WarehouseHandoverItem>> itemsByHandover = warehouseHandoverItemRepository
                .findByWarehouseHandover_HandoverIdIn(handovers.stream().map(WarehouseHandover::getHandoverId).toList())
                .stream()
                .collect(Collectors.groupingBy(item -> item.getWarehouseHandover().getHandoverId()));

        return handovers.stream()
                .map(handover -> HandoverMapper.toResponse(
                        handover, itemsByHandover.getOrDefault(handover.getHandoverId(), List.of())))
                .toList();
    }
}
