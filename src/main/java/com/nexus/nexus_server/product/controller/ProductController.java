package com.nexus.nexus_server.product.controller;

import com.nexus.nexus_server.product.dto.request.CreateProductRequest;
import com.nexus.nexus_server.product.dto.request.UpdateProductRequest;
import com.nexus.nexus_server.product.dto.response.ProductResponse;
import com.nexus.nexus_server.product.service.ProductService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/manufacturer/products")
@PreAuthorize("hasRole('MANUFACTURING_ADMIN')")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Retrieve all products.
    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.getAllProducts();
    }

    // Create a product.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @Valid @RequestBody CreateProductRequest request
    ) {
        return productService.createProduct(request);
    }

    // Update product details.
    @PutMapping("/{productId}")
    public ProductResponse updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return productService.updateProduct(productId, request);
    }

    // Deactivate a product.
    @DeleteMapping("/{productId}")
    public ProductResponse deactivateProduct(
            @PathVariable UUID productId
    ) {
        return productService.deactivateProduct(productId);
    }

    // Restore an inactive product.
    @PatchMapping("/{productId}/restore")
    public ProductResponse restoreProduct(
            @PathVariable UUID productId
    ) {
        return productService.restoreProduct(productId);
    }
}