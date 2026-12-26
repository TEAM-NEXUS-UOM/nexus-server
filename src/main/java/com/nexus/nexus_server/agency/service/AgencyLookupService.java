package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.AgentSummaryResponse;
import com.nexus.nexus_server.agency.dto.OutletSummaryResponse;
import com.nexus.nexus_server.agency.dto.StockItemResponse;
import com.nexus.nexus_server.agency.mapper.LookupMapper;
import com.nexus.nexus_server.agent.entity.OperationalArea;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.agent.repository.OperationalAreaRepository;
import com.nexus.nexus_server.agent.repository.RetailOutletRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read-only lists the agency manager needs to plan a delivery trip: agents, outlets and stock.
 * Only reads other modules' tables; changes to them stay with their owner modules.
 */
@Service
@Transactional(readOnly = true)
public class AgencyLookupService {

    private final AgentRepository agentRepository;
    private final OperationalAreaRepository operationalAreaRepository;
    private final RetailOutletRepository retailOutletRepository;
    private final AgencyInventoryRepository agencyInventoryRepository;
    private final ProductRepository productRepository;
    private final AgencyContextService agencyContextService;

    public AgencyLookupService(
            AgentRepository agentRepository,
            OperationalAreaRepository operationalAreaRepository,
            RetailOutletRepository retailOutletRepository,
            AgencyInventoryRepository agencyInventoryRepository,
            ProductRepository productRepository,
            AgencyContextService agencyContextService
    ) {
        this.agentRepository = agentRepository;
        this.operationalAreaRepository = operationalAreaRepository;
        this.retailOutletRepository = retailOutletRepository;
        this.agencyInventoryRepository = agencyInventoryRepository;
        this.productRepository = productRepository;
        this.agencyContextService = agencyContextService;
    }

    /** The agency's agents by name; activeOnly drops agents whose account is not ACTIVE. */
    public List<AgentSummaryResponse> listAgents(boolean activeOnly, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        return agentRepository.findByAgencyId(agencyId).stream()
                .map(LookupMapper::toResponse)
                .filter(agent -> !activeOnly || agent.active())
                .sorted(Comparator.comparing(AgentSummaryResponse::fullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Shops in the agency's operational areas, by name; activeOnly drops closed shops. */
    public List<OutletSummaryResponse> listOutlets(boolean activeOnly, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        Map<UUID, OperationalArea> areasById = operationalAreaRepository.findByAgencyId(agencyId).stream()
                .collect(Collectors.toMap(OperationalArea::getAreaId, Function.identity()));
        if (areasById.isEmpty()) {
            return List.of();
        }

        return retailOutletRepository.findByAreaIdInOrderByOutletNameAsc(areasById.keySet()).stream()
                .filter(outlet -> !activeOnly || outlet.isActive())
                .map(outlet -> LookupMapper.toResponse(outlet, areasById.get(outlet.getAreaId())))
                .toList();
    }

    /** The agency's stock by product name; inStockOnly keeps products with something available. */
    public List<StockItemResponse> listStock(boolean inStockOnly, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        List<AgencyInventory> inventoryRows = agencyInventoryRepository.findByAgencyId(agencyId);
        if (inventoryRows.isEmpty()) {
            return List.of();
        }

        List<UUID> productIds = inventoryRows.stream().map(AgencyInventory::getProductId).toList();
        Map<UUID, Product> productsById = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getProductId, Function.identity()));

        return inventoryRows.stream()
                .filter(row -> productsById.containsKey(row.getProductId()))
                .map(row -> LookupMapper.toResponse(row, productsById.get(row.getProductId())))
                .filter(item -> !inStockOnly || item.availableQuantity() > 0)
                .sorted(Comparator.comparing(StockItemResponse::productName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
