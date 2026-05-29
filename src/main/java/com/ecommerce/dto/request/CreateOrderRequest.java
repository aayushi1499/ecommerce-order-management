package com.ecommerce.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
    @NotEmpty @Valid List<OrderItemRequest> items,
    @NotBlank String shippingAddress,
    @NotBlank String paymentMethod,
    String notes
) {
    public record OrderItemRequest(
        @NotNull UUID productId,
        @NotNull @Min(1) Integer quantity
    ) {}
}
