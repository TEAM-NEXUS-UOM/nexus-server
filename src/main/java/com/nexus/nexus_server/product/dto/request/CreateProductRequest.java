package com.nexus.nexus_server.product.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateProductRequest(

        @NotBlank(message = "Product code is required")
        @Size(max = 50, message = "Product code cannot exceed 50 characters")
        String productCode,

        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name cannot exceed 150 characters")
        String productName,

        String description,

        @NotBlank(message = "Unit of measure is required")
        @Pattern(
                regexp = "UNIT|PACK|BOX|CASE|KG|LITRE",
                message = "Invalid unit of measure"
        )
        String unitOfMeasure,

        @DecimalMin(
                value = "0.001",
                message = "Unit weight must be greater than zero"
        )
        BigDecimal unitWeightKg

) {}
