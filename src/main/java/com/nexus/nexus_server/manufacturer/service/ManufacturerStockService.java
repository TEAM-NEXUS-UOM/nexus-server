package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.dto.request.StockAdjustmentRequest;
import com.nexus.nexus_server.manufacturer.dto.request.StockImportItemRequest;
import com.nexus.nexus_server.manufacturer.dto.request.StockImportRequest;
import com.nexus.nexus_server.manufacturer.dto.request.StockInRequest;
import com.nexus.nexus_server.manufacturer.dto.request.UpdateMinimumStockRequest;
import com.nexus.nexus_server.manufacturer.dto.response.ManufacturerStockResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockImportResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockMovementResponse;
import com.nexus.nexus_server.manufacturer.dto.response.StockSummaryResponse;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerInventory;
import com.nexus.nexus_server.manufacturer.entity.ManufacturerStockMovement;
import com.nexus.nexus_server.manufacturer.entity.ManufacturingAdmin;
import com.nexus.nexus_server.manufacturer.mapper.ManufacturerStockMapper;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerInventoryRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturerStockMovementRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ManufacturerStockService {

    private final ProductRepository productRepository;
    private final ManufacturerInventoryRepository inventoryRepository;
    private final ManufacturerStockMovementRepository movementRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;

    public ManufacturerStockService(
            ProductRepository productRepository,
            ManufacturerInventoryRepository inventoryRepository,
            ManufacturerStockMovementRepository movementRepository,
            ManufacturingAdminRepository manufacturingAdminRepository
    ) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
    }

    // Retrieve all active products with their stock details.
    public List<ManufacturerStockResponse> getAllStock() {

        List<Product> products = productRepository.findAllByIsActiveTrue();

        if (products.isEmpty()) {
            return List.of();
        }

        List<UUID> productIds = products.stream()
                .map(Product::getProductId)
                .toList();

        Map<UUID, ManufacturerInventory> inventoryByProductId =
                inventoryRepository.findAllByProduct_ProductIdIn(productIds)
                        .stream()
                        .collect(Collectors.toMap(
                                inventory -> inventory.getProduct().getProductId(),
                                Function.identity()
                        ));

        return products.stream()
                .map(product -> {
                    ManufacturerInventory inventory =
                            inventoryByProductId.get(product.getProductId());

                    if (inventory != null) {
                        return ManufacturerStockMapper.toStockResponse(inventory);
                    }

                    return createZeroStockResponse(product);
                })
                .toList();
    }

    // Retrieve stock details for one active product.
    public ManufacturerStockResponse getStockByProductId(UUID productId) {

        Product product = getActiveProduct(productId);

        return inventoryRepository.findByProduct_ProductId(productId)
                .map(ManufacturerStockMapper::toStockResponse)
                .orElseGet(() -> createZeroStockResponse(product));
    }

    // Calculate the overall manufacturer stock summary.
    public StockSummaryResponse getStockSummary() {

        List<Product> products = productRepository.findAllByIsActiveTrue();

        if (products.isEmpty()) {
            return new StockSummaryResponse(0, 0, 0, 0, 0, 0);
        }

        List<UUID> productIds = products.stream()
                .map(Product::getProductId)
                .toList();

        List<ManufacturerInventory> inventories =
                inventoryRepository.findAllByProduct_ProductIdIn(productIds);

        long totalQuantityOnHand = inventories.stream()
                .mapToLong(ManufacturerInventory::getQuantityOnHand)
                .sum();

        long totalQuantityReserved = inventories.stream()
                .mapToLong(ManufacturerInventory::getQuantityReserved)
                .sum();

        long totalQuantityAvailable =
                totalQuantityOnHand - totalQuantityReserved;

        Map<UUID, ManufacturerInventory> inventoryByProductId =
                inventories.stream()
                        .collect(Collectors.toMap(
                                inventory -> inventory.getProduct().getProductId(),
                                Function.identity()
                        ));

        long lowStockProducts = 0;
        long outOfStockProducts = 0;

        for (Product product : products) {

            ManufacturerInventory inventory =
                    inventoryByProductId.get(product.getProductId());

            int quantityAvailable = inventory == null
                    ? 0
                    : inventory.getQuantityOnHand()
                    - inventory.getQuantityReserved();

            int minimumStockLevel = inventory == null
                    ? 0
                    : inventory.getMinimumStockLevel();

            if (quantityAvailable <= minimumStockLevel) {
                lowStockProducts++;
            }

            if (quantityAvailable == 0) {
                outOfStockProducts++;
            }
        }

        return new StockSummaryResponse(
                products.size(),
                totalQuantityOnHand,
                totalQuantityReserved,
                totalQuantityAvailable,
                lowStockProducts,
                outOfStockProducts
        );
    }

    // Add received stock to the inventory.
    @Transactional
    public ManufacturerStockResponse receiveStock(
            StockInRequest request,
            UUID performedBy
    ) {
        ManufacturingAdmin admin = getManufacturingAdmin(performedBy);
        Product product = getActiveProduct(request.productId());

        ManufacturerInventory inventory =
                inventoryRepository.findByProductIdForUpdate(request.productId())
                        .orElseGet(() -> createInventory(product));

        inventory.setQuantityOnHand(
                inventory.getQuantityOnHand() + request.quantity()
        );

        inventory = inventoryRepository.save(inventory);

        saveMovement(
                inventory,
                admin.getUserId(),
                "STOCK_IN",
                request.quantity(),
                "INVENTORY",
                inventory.getInventoryId(),
                request.note()
        );

        return ManufacturerStockMapper.toStockResponse(inventory);
    }

    // Set the stock quantity to a new value.
    @Transactional
    public ManufacturerStockResponse adjustStock(
            StockAdjustmentRequest request,
            UUID performedBy
    ) {
        ManufacturingAdmin admin = getManufacturingAdmin(performedBy);
        Product product = getActiveProduct(request.productId());

        ManufacturerInventory inventory =
                inventoryRepository.findByProductIdForUpdate(request.productId())
                        .orElseGet(() -> createInventory(product));

        int oldQuantity = inventory.getQuantityOnHand();
        int newQuantity = request.newQuantityOnHand();

        if (newQuantity < inventory.getQuantityReserved()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New quantity cannot be lower than reserved quantity."
            );
        }

        int difference = Math.abs(newQuantity - oldQuantity);

        if (difference == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The new quantity is the same as the current quantity."
            );
        }

        inventory.setQuantityOnHand(newQuantity);
        inventory = inventoryRepository.save(inventory);

        String adjustmentNote = request.note();

        // Keep the adjustment direction visible in movement history.
        String direction = newQuantity > oldQuantity
                ? "Increase"
                : "Decrease";

        adjustmentNote = direction + " from " + oldQuantity
                + " to " + newQuantity
                + (adjustmentNote == null || adjustmentNote.isBlank()
                ? ""
                : ". " + adjustmentNote);

        saveMovement(
                inventory,
                admin.getUserId(),
                "ADJUSTMENT",
                difference,
                "INVENTORY",
                inventory.getInventoryId(),
                adjustmentNote
        );

        return ManufacturerStockMapper.toStockResponse(inventory);
    }

    // Update the minimum stock level for a product.
    @Transactional
    public ManufacturerStockResponse updateMinimumStock(
            UUID productId,
            UpdateMinimumStockRequest request
    ) {
        Product product = getActiveProduct(productId);

        ManufacturerInventory inventory =
                inventoryRepository.findByProductIdForUpdate(productId)
                        .orElseGet(() -> createInventory(product));

        inventory.setMinimumStockLevel(request.minimumStockLevel());

        inventory = inventoryRepository.save(inventory);

        return ManufacturerStockMapper.toStockResponse(inventory);
    }

    // Retrieve all stock movements.
    public List<StockMovementResponse> getAllMovements() {

        return movementRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ManufacturerStockMapper::toMovementResponse)
                .toList();
    }

    // Retrieve stock movements for one product.
    public List<StockMovementResponse> getMovementsByProductId(
            UUID productId
    ) {
        getActiveProduct(productId);

        return movementRepository
                .findByInventory_Product_ProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(ManufacturerStockMapper::toMovementResponse)
                .toList();
    }

    // Import all stock rows atomically.
    @Transactional
    public StockImportResponse importStock(
            StockImportRequest request,
            UUID performedBy
    ) {
        ManufacturingAdmin admin = getManufacturingAdmin(performedBy);

        long totalQuantity = 0;
        int savedCount = 0;

        for (StockImportItemRequest row : request.items()) {

            Product product = getActiveProduct(row.productId());

            ManufacturerInventory inventory =
                    inventoryRepository.findByProductIdForUpdate(row.productId())
                            .orElseGet(() -> createInventory(product));

            inventory.setQuantityOnHand(
                    inventory.getQuantityOnHand() + row.quantity()
            );

            inventory = inventoryRepository.save(inventory);

            String note = request.note();

            if (note == null || note.isBlank()) {
                note = "Excel stock import: " + request.fileName();
            }

            saveMovement(
                    inventory,
                    admin.getUserId(),
                    "STOCK_IN",
                    row.quantity(),
                    "INVENTORY",
                    inventory.getInventoryId(),
                    note
            );

            totalQuantity += row.quantity();
            savedCount++;
        }

        return new StockImportResponse(savedCount, totalQuantity);
    }

    // Find an active product or return 404.
    private Product getActiveProduct(UUID productId) {

        return productRepository
                .findByProductIdAndIsActiveTrue(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Active product not found")
                );
    }

    // Verify that the authenticated user is a manufacturing admin.
    private ManufacturingAdmin getManufacturingAdmin(UUID userId) {

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user not found."
            );
        }

        return manufacturingAdminRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Manufacturing admin access required."
                        )
                );
    }

    // Create an inventory record for a product that has no record yet.
    private ManufacturerInventory createInventory(Product product) {

        ManufacturerInventory inventory = new ManufacturerInventory();

        inventory.setProduct(product);
        inventory.setQuantityOnHand(0);
        inventory.setQuantityReserved(0);
        inventory.setMinimumStockLevel(0);

        return inventoryRepository.save(inventory);
    }

    // Save a stock movement record.
    private void saveMovement(
            ManufacturerInventory inventory,
            UUID performedBy,
            String movementType,
            int quantity,
            String referenceType,
            UUID referenceId,
            String note
    ) {
        ManufacturerStockMovement movement =
                new ManufacturerStockMovement();

        movement.setInventory(inventory);
        movement.setPerformedBy(performedBy);
        movement.setMovementType(movementType);
        movement.setQuantity(quantity);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setNote(note);

        movementRepository.save(movement);
    }

    // Build a zero-stock response when no inventory record exists.
    private ManufacturerStockResponse createZeroStockResponse(Product product) {

        return new ManufacturerStockResponse(
                null,
                product.getProductId(),
                product.getProductCode(),
                product.getProductName(),
                product.getUnitOfMeasure(),
                0,
                0,
                0,
                0,
                true,
                null
        );
    }
}