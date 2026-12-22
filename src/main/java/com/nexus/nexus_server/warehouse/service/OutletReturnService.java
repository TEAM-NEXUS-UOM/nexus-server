package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.agent.repository.RetailOutletRepository;
import com.nexus.nexus_server.product.repository.ProductRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.*;
import com.nexus.nexus_server.warehouse.entity.OutletReturn;
import com.nexus.nexus_server.warehouse.entity.OutletReturnItem;
import com.nexus.nexus_server.warehouse.enums.OutletReturnStatus;
import com.nexus.nexus_server.warehouse.repository.OutletReturnItemRepository;
import com.nexus.nexus_server.warehouse.repository.OutletReturnRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class OutletReturnService {
    private final OutletReturnRepository returnRepository;
    private final OutletReturnItemRepository itemRepository;
    private final RetailOutletRepository outletRepository;
    private final ProductRepository productRepository;
    @PersistenceContext private EntityManager entityManager;

    public OutletReturnService(OutletReturnRepository returnRepository,
            OutletReturnItemRepository itemRepository,
            RetailOutletRepository outletRepository, ProductRepository productRepository) {
        this.returnRepository = returnRepository;
        this.itemRepository = itemRepository;
        this.outletRepository = outletRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public OutletReturnResponse create(CreateOutletReturnRequest request, CustomUserDetails user) {
        UUID agentId = user.getUserId();
        if (!outletRepository.existsById(request.outletId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Outlet not found");
        }
        for (OutletReturnItemRequest item : request.items()) {
            if (!productRepository.existsById(item.productId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + item.productId());
            }
        }

        OutletReturn entity = new OutletReturn();
        entity.setOutletId(request.outletId());
        entity.setRecordedBy(agentId);
        entity.setReason(request.reason().trim());
        entity.setStatus(OutletReturnStatus.REQUESTED);
        // New variable instead of reassigning 'entity': the lambda below needs an effectively final reference
        OutletReturn saved = returnRepository.saveAndFlush(entity);

        List<OutletReturnItem> savedItems = request.items().stream().map(item -> {
            OutletReturnItem line = new OutletReturnItem();
            line.setReturnId(saved.getReturnId());
            line.setProductId(item.productId());
            line.setQuantity(item.quantity());
            line.setItemCondition(item.itemCondition());
            return line;
        }).toList();
        savedItems = itemRepository.saveAll(savedItems);
        entityManager.refresh(saved);
        List<OutletReturnItemResponse> itemResponses = savedItems.stream().map(i ->
            new OutletReturnItemResponse(i.getReturnItemId(), i.getProductId(), i.getQuantity(), i.getItemCondition())).toList();
        return toResponse(saved, itemResponses);
    }

    private OutletReturnResponse toResponse(OutletReturn entity, List<OutletReturnItemResponse> items) {
        return new OutletReturnResponse(entity.getReturnId(), entity.getOutletId(), entity.getRecordedBy(),
            entity.getCollectedStopId(), entity.getReason(), entity.getStatus(), entity.getCreatedAt(),
            entity.getCollectedAt(), items);
    }
}
