package com.ecommerce.dto.response;

import com.ecommerce.model.Order;
import com.ecommerce.model.OrderItem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id,
    String orderNumber,
    String status,
    BigDecimal totalAmount,
    String shippingAddress,
    String paymentMethod,
    String trackingNumber,
    List<OrderItemResponse> items,
    LocalDateTime createdAt,
    LocalDateTime shippedAt,
    LocalDateTime deliveredAt
) {
    public record OrderItemResponse(UUID productId, String productName, String sku, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
        static OrderItemResponse from(OrderItem i) {
            return new OrderItemResponse(
                i.getProduct().getId(), i.getProduct().getName(), i.getProduct().getSku(),
                i.getQuantity(), i.getUnitPrice(), i.getSubtotal()
            );
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(
            o.getId(), o.getOrderNumber(), o.getStatus().name(), o.getTotalAmount(),
            o.getShippingAddress(), o.getPaymentMethod(), o.getTrackingNumber(),
            o.getItems().stream().map(OrderItemResponse::from).toList(),
            o.getCreatedAt(), o.getShippedAt(), o.getDeliveredAt()
        );
    }
}
