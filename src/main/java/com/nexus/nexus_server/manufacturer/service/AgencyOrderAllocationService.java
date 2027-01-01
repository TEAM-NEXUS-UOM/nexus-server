
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderItemAllocationResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AgencyOrderAllocationService {

    private static final String PENDING = "PENDING";
    private static final String REJECTED = "REJECTED";

    private final AgencyOrderItemRepository agencyOrderItemRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;

    public AgencyOrderAllocationService(
            AgencyOrderItemRepository agencyOrderItemRepository,
            ManufacturingAdminRepository manufacturingAdminRepository
    ) {
        this.agencyOrderItemRepository = agencyOrderItemRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
    }

    /**
     * Reject an individual agency order item.
     *
     * Rejected items are excluded from report-wide stock allocation.
     * This method does not reserve or modify manufacturer stock.
     */
    @Transactional
    public AgencyOrderItemAllocationResponse reject(
            UUID itemId,
            UUID performedBy
    ) {
        if (performedBy == null ||
                !manufacturingAdminRepository.existsById(performedBy)) {
            throw new ConflictException(
                    "Only an authorised Manufacturing Admin can reject an order item."
            );
        }

        AgencyOrderItem item = agencyOrderItemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agency order item not found: " + itemId
                ));

        String orderStatus = item.getAgencyOrder().getStatus();

        if (!AgencyOrderStatus.DRAFT.name().equals(orderStatus)
                && !AgencyOrderStatus.CONFIRMED.name().equals(orderStatus)) {
            throw new ConflictException(
                    "Order is " + orderStatus + "; its items cannot be rejected"
            );
        }

        String currentStatus = item.getManufacturerAllocationStatus();

        if (REJECTED.equals(currentStatus)) {
            throw new ConflictException(
                    "This agency order item has already been rejected."
            );
        }

        if (!PENDING.equals(currentStatus)) {
            throw new ConflictException(
                    "Only pending agency order items can be rejected."
            );
        }

        item.setManufacturerAllocationStatus(REJECTED);
        item.setManufacturerAllocatedQty(0);

        AgencyOrderItem saved = agencyOrderItemRepository.save(item);

        return new AgencyOrderItemAllocationResponse(
                saved.getOrderItemId(),
                saved.getProduct().getProductId(),
                saved.getProduct().getProductName(),
                saved.getRequestedQty(),
                null,
                null,
                null,
                null,
                saved.getManufacturerAllocatedQty(),
                saved.getManufacturerAllocationStatus(),
                "Agency order item rejected successfully."
        );
    }
}