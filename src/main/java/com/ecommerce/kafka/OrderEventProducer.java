package com.ecommerce.kafka;

import com.ecommerce.model.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    public void publishOrderCreated(Order order) {
        publish(OrderEvent.builder()
            .eventId(UUID.randomUUID())
            .eventType("ORDER_CREATED")
            .orderId(order.getId())
            .orderNumber(order.getOrderNumber())
            .userId(order.getUser().getId())
            .status(order.getStatus().name())
            .totalAmount(order.getTotalAmount())
            .timestamp(LocalDateTime.now())
            .build());
    }

    public void publishOrderStatusChanged(Order order, Order.Status previousStatus) {
        publish(OrderEvent.builder()
            .eventId(UUID.randomUUID())
            .eventType("ORDER_STATUS_CHANGED")
            .orderId(order.getId())
            .orderNumber(order.getOrderNumber())
            .userId(order.getUser().getId())
            .status(order.getStatus().name())
            .previousStatus(previousStatus.name())
            .totalAmount(order.getTotalAmount())
            .timestamp(LocalDateTime.now())
            .build());
    }

    private void publish(OrderEvent event) {
        CompletableFuture<SendResult<String, OrderEvent>> future =
            kafkaTemplate.send(orderEventsTopic, event.getOrderId().toString(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish OrderEvent [{}]: {}", event.getEventType(), ex.getMessage());
            } else {
                log.info("Published OrderEvent [{}] for order {} to partition {}",
                    event.getEventType(), event.getOrderNumber(),
                    result.getRecordMetadata().partition());
            }
        });
    }

    public record OrderEvent(
        UUID eventId,
        String eventType,
        UUID orderId,
        String orderNumber,
        UUID userId,
        String status,
        String previousStatus,
        BigDecimal totalAmount,
        LocalDateTime timestamp
    ) {
        @lombok.Builder
        public OrderEvent {}
    }
}
