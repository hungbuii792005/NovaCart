package com.ecommerce.messaging;

import com.ecommerce.messaging.event.OrderCreatedDomainEvent;
import com.ecommerce.messaging.listener.OrderCreatedKafkaListener;
import com.ecommerce.messaging.producer.OrderEventProducer;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class KafkaTransactionBoundaryTest {
    @Test
    void listenerMapsDomainEventToSafeKafkaEvent() {
        OrderEventProducer producer = mock(OrderEventProducer.class);
        new OrderCreatedKafkaListener(producer).onOrderCreated(new OrderCreatedDomainEvent(10L));
        verify(producer).publish(argThat(event -> event.orderId().equals(10L) && "ORDER_CREATED".equals(event.eventType())));
    }
}
