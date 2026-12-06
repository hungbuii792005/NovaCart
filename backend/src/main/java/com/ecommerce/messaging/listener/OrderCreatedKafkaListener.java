package com.ecommerce.messaging.listener;

import com.ecommerce.messaging.event.OrderCreatedDomainEvent;
import com.ecommerce.messaging.event.OrderCreatedEvent;
import com.ecommerce.messaging.producer.OrderEventProducer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "true")
public class OrderCreatedKafkaListener {
    private final OrderEventProducer producer;

    public OrderCreatedKafkaListener(OrderEventProducer producer) { this.producer = producer; }

    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreatedDomainEvent event) {
        producer.publish(OrderCreatedEvent.of(event.orderId()));
    }
}
