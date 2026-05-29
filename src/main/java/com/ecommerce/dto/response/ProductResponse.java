package com.ecommerce.dto.response;

import com.ecommerce.model.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ProductResponse(
    UUID id,
    String name,
    String description,
    String sku,
    BigDecimal price,
    Integer stockQuantity,
    String category,
    String imageUrl,
    String status,
    LocalDateTime createdAt
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(
            p.getId(), p.getName(), p.getDescription(), p.getSku(),
            p.getPrice(), p.getStockQuantity(), p.getCategory(),
            p.getImageUrl(), p.getStatus().name(), p.getCreatedAt()
        );
    }
}
