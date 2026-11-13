package com.ecommerce.messaging.consumer;

import com.ecommerce.messaging.event.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "true")
public class OrderEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    @KafkaListener(topics = "${app.kafka.topic:order.created}", groupId = "${spring.kafka.consumer.group-id:ecommerce-order-events}")
    public void consume(OrderCreatedEvent event) {
        if (event == null || event.orderId() == null || event.eventId() == null || !"ORDER_CREATED".equals(event.eventType())) {
            log.warn("Ignoring invalid order-created event");
            return;
        }
        log.info("Consumed order event eventId={} eventType={} orderId={}", event.eventId(), event.eventType(), event.orderId());
    }
}
