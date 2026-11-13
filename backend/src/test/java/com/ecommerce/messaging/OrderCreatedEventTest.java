package com.ecommerce.messaging;

import com.ecommerce.messaging.event.OrderCreatedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderCreatedEventTest {
    @Test
    void createsSafeVersionedEvent() {
        OrderCreatedEvent event = OrderCreatedEvent.of(42L);
        assertNotNull(event.eventId());
        assertEquals("ORDER_CREATED", event.eventType());
        assertEquals(1, event.version());
        assertEquals(42L, event.orderId());
        assertNotNull(event.occurredAt());
    }
}
