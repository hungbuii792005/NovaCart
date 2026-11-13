package com.ecommerce.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(String eventId, String eventType, int version, Long orderId, Instant occurredAt) {
    public static OrderCreatedEvent of(Long orderId) {
        return new OrderCreatedEvent(UUID.randomUUID().toString(), "ORDER_CREATED", 1, orderId, Instant.now());
    }
}
