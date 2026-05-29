package com.ecommerce.dto.request;

import com.ecommerce.model.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateProductRequest(
    @Size(max = 300) String name,
    String description,
    @DecimalMin("0.01") BigDecimal price,
    @Min(0) Integer stockQuantity,
    @Size(max = 100) String category,
    @Size(max = 500) String imageUrl,
    Product.Status status
) {}
