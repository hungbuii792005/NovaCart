package com.ecommerce.messaging;

import com.ecommerce.messaging.event.OrderCreatedDomainEvent;
import com.ecommerce.messaging.producer.OrderEventProducer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.mockito.Mockito.*;

@SpringBootTest
@TestPropertySource(properties = {"app.security.jwt.secret=test-only-secret-with-at-least-32-characters", "app.kafka.enabled=true", "spring.kafka.bootstrap-servers=localhost:9092"})
@EnabledIfEnvironmentVariable(named = "RUN_KAFKA_INTEGRATION", matches = "true")
class KafkaTransactionBoundaryIntegrationTest {
    @Autowired private ApplicationEventPublisher publisher;
    @Autowired private PlatformTransactionManager transactionManager;
    @MockBean private OrderEventProducer producer;

    @Test
    void publishesAfterCommit() {
        OrderCreatedDomainEvent event = new OrderCreatedDomainEvent(10L);
        new TransactionTemplate(transactionManager).execute(status -> { publisher.publishEvent(event); return null; });
        verify(producer, timeout(1000)).publish(argThat(value -> value.orderId().equals(10L)));
    }

    @Test
    void doesNotPublishAfterRollback() {
        OrderCreatedDomainEvent event = new OrderCreatedDomainEvent(11L);
        new TransactionTemplate(transactionManager).execute(status -> { publisher.publishEvent(event); status.setRollbackOnly(); return null; });
        verifyNoInteractions(producer);
    }
}
