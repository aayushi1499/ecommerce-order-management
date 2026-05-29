package com.ecommerce.service;

import com.ecommerce.dto.request.CreateOrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.kafka.OrderEventProducer;
import com.ecommerce.model.Order;
import com.ecommerce.model.OrderItem;
import com.ecommerce.model.Product;
import com.ecommerce.model.User;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderEventProducer eventProducer;

    private static final AtomicInteger SEQ = new AtomicInteger(1000);

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Order order = Order.builder()
            .orderNumber(generateOrderNumber())
            .user(user)
            .shippingAddress(request.shippingAddress())
            .paymentMethod(request.paymentMethod())
            .notes(request.notes())
            .build();

        for (var itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemRequest.productId()));

            if (!product.hasStock(itemRequest.quantity())) {
                throw new BadRequestException("Insufficient stock for product: " + product.getSku());
            }

            int updated = productRepository.decrementStock(product.getId(), itemRequest.quantity());
            if (updated == 0) {
                throw new BadRequestException("Stock conflict for product: " + product.getSku());
            }

            OrderItem item = OrderItem.builder()
                .product(product)
                .quantity(itemRequest.quantity())
                .unitPrice(product.getPrice())
                .subtotal(product.getPrice())
                .build();

            order.addItem(item);
        }

        order.recalculateTotal();
        order.setStatus(Order.Status.CONFIRMED);
        Order saved = orderRepository.save(order);

        eventProducer.publishOrderCreated(saved);
        log.info("Order created: {} for user: {}", saved.getOrderNumber(), userId);

        return OrderResponse.from(saved);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, Order.Status newStatus, UUID requesterId) {
        Order order = orderRepository.findByIdWithItems(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        validateStatusTransition(order.getStatus(), newStatus);
        Order.Status previousStatus = order.getStatus();
        order.setStatus(newStatus);

        if (newStatus == Order.Status.SHIPPED) order.setShippedAt(LocalDateTime.now());
        if (newStatus == Order.Status.DELIVERED) order.setDeliveredAt(LocalDateTime.now());

        Order updated = orderRepository.save(order);
        eventProducer.publishOrderStatusChanged(updated, previousStatus);

        return OrderResponse.from(updated);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getUserOrders(UUID userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId, UUID userId) {
        Order order = orderRepository.findByIdWithItems(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getUser().getId().equals(userId)) {
            throw new BadRequestException("Access denied");
        }

        return OrderResponse.from(order);
    }

    private void validateStatusTransition(Order.Status current, Order.Status next) {
        boolean valid = switch (current) {
            case PENDING -> next == Order.Status.CONFIRMED || next == Order.Status.CANCELLED;
            case CONFIRMED -> next == Order.Status.PROCESSING || next == Order.Status.CANCELLED;
            case PROCESSING -> next == Order.Status.SHIPPED || next == Order.Status.CANCELLED;
            case SHIPPED -> next == Order.Status.DELIVERED;
            case DELIVERED -> next == Order.Status.REFUNDED;
            default -> false;
        };

        if (!valid) {
            throw new BadRequestException(
                String.format("Invalid status transition: %s -> %s", current, next)
            );
        }
    }

    private String generateOrderNumber() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "ORD-" + date + "-" + SEQ.getAndIncrement();
    }
}
