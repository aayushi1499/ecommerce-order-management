package com.ecommerce.controller;

import com.ecommerce.dto.request.CreateOrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.model.Order;
import com.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Orders", description = "Order management with Kafka event streaming")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place a new order — publishes ORDER_CREATED Kafka event on success")
    public OrderResponse create(
        @Valid @RequestBody CreateOrderRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return orderService.createOrder(request, UUID.fromString(userDetails.getUsername()));
    }

    @GetMapping
    @Operation(summary = "Get current user's order history")
    public Page<OrderResponse> getMyOrders(
        @AuthenticationPrincipal UserDetails userDetails,
        @PageableDefault(size = 10, sort = "createdAt") Pageable pageable
    ) {
        return orderService.getUserOrders(UUID.fromString(userDetails.getUsername()), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order detail by ID")
    public OrderResponse getById(
        @PathVariable UUID id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return orderService.getOrder(id, UUID.fromString(userDetails.getUsername()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update order status (Admin only) — publishes ORDER_STATUS_CHANGED Kafka event")
    public OrderResponse updateStatus(
        @PathVariable UUID id,
        @RequestParam Order.Status status,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return orderService.updateStatus(id, status, UUID.fromString(userDetails.getUsername()));
    }
}
