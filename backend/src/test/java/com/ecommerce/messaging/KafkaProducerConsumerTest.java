package com.ecommerce.messaging;

import com.ecommerce.messaging.config.KafkaAppProperties;
import com.ecommerce.messaging.consumer.OrderEventConsumer;
import com.ecommerce.messaging.event.OrderCreatedEvent;
import com.ecommerce.messaging.producer.KafkaOrderEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class KafkaProducerConsumerTest {
    @Test
    void producerUsesTopicAndOrderIdKey() {
        KafkaTemplate<String, OrderCreatedEvent> template = mock(KafkaTemplate.class);
        KafkaAppProperties properties = new KafkaAppProperties(); properties.setTopic("order.created");
        CompletableFuture<SendResult<String, OrderCreatedEvent>> future = new CompletableFuture<>();
        when(template.send(anyString(), anyString(), any())).thenReturn(future);
        OrderCreatedEvent event = OrderCreatedEvent.of(42L);
        new KafkaOrderEventProducer(template, properties).publish(event);
        verify(template).send("order.created", "42", event);
    }

    @Test
    void producerFailureDoesNotEscapeCheckoutBoundary() {
        KafkaTemplate<String, OrderCreatedEvent> template = mock(KafkaTemplate.class);
        when(template.send(anyString(), anyString(), any())).thenThrow(new RuntimeException("broker unavailable"));
        KafkaAppProperties properties = new KafkaAppProperties(); properties.setTopic("order.created");
        assertDoesNotThrow(() -> new KafkaOrderEventProducer(template, properties).publish(OrderCreatedEvent.of(7L)));
    }

    @Test
    void consumerAcceptsValidAndIgnoresInvalidEvents() {
        OrderEventConsumer consumer = new OrderEventConsumer();
        assertDoesNotThrow(() -> consumer.consume(OrderCreatedEvent.of(1L)));
        assertDoesNotThrow(() -> consumer.consume(new OrderCreatedEvent("id", "INVALID", 1, 2L, java.time.Instant.now())));
        assertDoesNotThrow(() -> consumer.consume(null));
    }
}
