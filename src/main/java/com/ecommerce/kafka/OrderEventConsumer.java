package com.ecommerce.kafka;

import com.ecommerce.kafka.OrderEventProducer.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderEventConsumer {

    @KafkaListener(
        topics = "${app.kafka.topics.order-events}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeOrderEvent(ConsumerRecord<String, OrderEvent> record, Acknowledgment ack) {
        OrderEvent event = record.value();
        log.info("Consumed OrderEvent [{}] for order: {} | partition: {} | offset: {}",
            event.eventType(), event.orderNumber(), record.partition(), record.offset());

        try {
            processEvent(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process OrderEvent [{}] for order {}: {}",
                event.eventType(), event.orderNumber(), e.getMessage());
            // In production: send to dead-letter topic or retry queue
        }
    }

    private void processEvent(OrderEvent event) {
        switch (event.eventType()) {
            case "ORDER_CREATED" -> handleOrderCreated(event);
            case "ORDER_STATUS_CHANGED" -> handleStatusChanged(event);
            default -> log.warn("Unknown event type: {}", event.eventType());
        }
    }

    private void handleOrderCreated(OrderEvent event) {
        log.info("Processing ORDER_CREATED for {} - amount: {}", event.orderNumber(), event.totalAmount());
        // In production: send confirmation email, update inventory, notify warehouse
    }

    private void handleStatusChanged(OrderEvent event) {
        log.info("Order {} status changed: {} -> {}", event.orderNumber(), event.previousStatus(), event.status());
        // In production: send status update notification to customer
    }
}
