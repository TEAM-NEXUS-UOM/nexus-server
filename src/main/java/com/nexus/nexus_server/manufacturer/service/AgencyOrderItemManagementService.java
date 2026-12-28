package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.request.UpdateAgencyOrderItemRequest;
import com.nexus.nexus_server.manufacturer.dto.response.AgencyOrderItemResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.enums.AgencyOrderStatus;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AgencyOrderItemManagementService {

    private final AgencyOrderItemRepository agencyOrderItemRepository;

    public AgencyOrderItemManagementService(
            AgencyOrderItemRepository agencyOrderItemRepository
    ) {
        this.agencyOrderItemRepository = agencyOrderItemRepository;
    }

    @Transactional
    public AgencyOrderItemResponse updateRequestedQuantity(
            UUID itemId,
            @Valid UpdateAgencyOrderItemRequest request
    ) {
        AgencyOrderItem item = agencyOrderItemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agency order item not found: " + itemId
                ));

        if (!AgencyOrderStatus.DRAFT.name().equals(
                item.getAgencyOrder().getStatus()
        )) {
            throw new ConflictException(
                    "Only items in DRAFT agency orders can be edited."
            );
        }

        if (request.requestedQty() == null || request.requestedQty() <= 0) {
            throw new ConflictException(
                    "Requested quantity must be greater than zero."
            );
        }

        if (request.requestedQty() < item.getAllocatedQty()) {
            throw new ConflictException(
                    "Requested quantity cannot be lower than the quantity already allocated."
            );
        }

        item.setRequestedQty(request.requestedQty());

        AgencyOrderItem saved = agencyOrderItemRepository.save(item);

        return new AgencyOrderItemResponse(
                saved.getOrderItemId(),
                saved.getProduct().getProductId(),
                saved.getProduct().getProductName(),
                saved.getRequestedQty(),
                saved.getManufacturerAllocatedQty(),
                saved.getManufacturerAllocationStatus()
        );
    }
}