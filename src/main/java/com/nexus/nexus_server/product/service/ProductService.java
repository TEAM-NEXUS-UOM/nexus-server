package com.nexus.nexus_server.product.service;

import com.nexus.nexus_server.product.dto.request.CreateProductRequest;
import com.nexus.nexus_server.product.dto.request.UpdateProductRequest;
import com.nexus.nexus_server.product.dto.response.ProductResponse;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Retrieve all products, including inactive products.
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Create a new product.
    public ProductResponse createProduct(CreateProductRequest request) {
        String productCode = normalizeCode(request.productCode());

        if (productRepository.findByProductCode(productCode).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A product with this product code already exists"
            );
        }

        Product product = new Product();

        product.setProductCode(productCode);
        product.setProductName(request.productName().trim());
        product.setDescription(normalizeDescription(request.description()));
        product.setUnitOfMeasure(request.unitOfMeasure());
        product.setUnitWeightKg(request.unitWeightKg());
        product.setIsActive(true);

        OffsetDateTime now = OffsetDateTime.now();
        product.setCreatedAt(now);
        product.setUpdatedAt(now);

        return toResponse(productRepository.save(product));
    }

    // Update an existing product.
    public ProductResponse updateProduct(
            UUID productId,
            UpdateProductRequest request
    ) {
        Product product = getProduct(productId);

        String productCode = normalizeCode(request.productCode());

        productRepository.findByProductCode(productCode)
                .filter(existing -> !existing.getProductId().equals(productId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A product with this product code already exists"
                    );
                });

        product.setProductCode(productCode);
        product.setProductName(request.productName().trim());
        product.setDescription(normalizeDescription(request.description()));
        product.setUnitOfMeasure(request.unitOfMeasure());
        product.setUnitWeightKg(request.unitWeightKg());

        return toResponse(productRepository.save(product));
    }

    // Soft-delete a product by marking it inactive.
    public ProductResponse deactivateProduct(UUID productId) {
        Product product = getProduct(productId);

        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product is already inactive"
            );
        }

        product.setIsActive(false);

        return toResponse(productRepository.save(product));
    }

    // Restore a previously deactivated product.
    public ProductResponse restoreProduct(UUID productId) {
        Product product = getProduct(productId);

        if (Boolean.TRUE.equals(product.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product is already active"
            );
        }

        product.setIsActive(true);

        return toResponse(productRepository.save(product));
    }

    // Find a product or return 404.
    private Product getProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));
    }

    // Normalize product codes before saving.
    private String normalizeCode(String productCode) {
        return productCode.trim().toUpperCase();
    }

    // Store empty descriptions as null.
    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    // Convert entity to API response.
    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getProductId(),
                product.getProductCode(),
                product.getProductName(),
                product.getDescription(),
                product.getUnitOfMeasure(),
                product.getUnitWeightKg(),
                product.getIsActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}