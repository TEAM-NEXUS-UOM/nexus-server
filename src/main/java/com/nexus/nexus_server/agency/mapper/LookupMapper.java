package com.nexus.nexus_server.agency.mapper;

import com.nexus.nexus_server.agency.dto.AgentSummaryResponse;
import com.nexus.nexus_server.agency.dto.OutletSummaryResponse;
import com.nexus.nexus_server.agency.dto.StockItemResponse;
import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.entity.OperationalArea;
import com.nexus.nexus_server.agent.entity.RetailOutlet;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;

/** Converts agents, outlets and stock rows into the trip planner's lookup responses. */
public final class LookupMapper {

    private LookupMapper() {
        // Utility class: only static methods, no instances
    }

    public static AgentSummaryResponse toResponse(Agent agent) {
        AppUser user = agent.getUser();
        return new AgentSummaryResponse(
                agent.getUserId(),
                agent.getEmployeeCode(),
                user.getFullName(),
                user.getContactNumber(),
                user.getAccountStatus() == AccountStatus.ACTIVE
        );
    }

    public static OutletSummaryResponse toResponse(RetailOutlet outlet, OperationalArea area) {
        return new OutletSummaryResponse(
                outlet.getOutletId(),
                outlet.getOutletCode(),
                outlet.getOutletName(),
                area.getAreaId(),
                area.getAreaName(),
                outlet.getAddress(),
                outlet.getContactNumber(),
                outlet.getLatitude(),
                outlet.getLongitude(),
                outlet.isActive()
        );
    }

    public static StockItemResponse toResponse(AgencyInventory inventory, Product product) {
        int onHand = valueOrZero(inventory.getQuantityOnHand());
        int reserved = valueOrZero(inventory.getQuantityReserved());
        return new StockItemResponse(
                product.getProductId(),
                product.getProductCode(),
                product.getProductName(),
                product.getUnitOfMeasure(),
                product.getUnitWeightKg(),
                onHand,
                reserved,
                Math.max(onHand - reserved, 0),
                inventory.getReorderLevel()
        );
    }

    private static int valueOrZero(Integer quantity) {
        return quantity == null ? 0 : quantity;
    }
}
