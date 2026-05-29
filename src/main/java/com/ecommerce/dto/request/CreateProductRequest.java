package com.ecommerce.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(
    @NotBlank @Size(max = 300) String name,
    String description,
    @NotBlank @Size(max = 100) String sku,
    @NotNull @DecimalMin("0.01") BigDecimal price,
    @NotNull @Min(0) Integer stockQuantity,
    @Size(max = 100) String category,
    @Size(max = 500) String imageUrl
) {}
