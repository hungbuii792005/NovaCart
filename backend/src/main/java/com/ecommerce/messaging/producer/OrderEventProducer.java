package com.ecommerce.messaging.producer;

import com.ecommerce.messaging.event.OrderCreatedEvent;

public interface OrderEventProducer {
    void publish(OrderCreatedEvent event);
}
