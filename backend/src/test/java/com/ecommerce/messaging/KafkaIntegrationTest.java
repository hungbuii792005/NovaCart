package com.ecommerce.messaging;

import com.ecommerce.messaging.event.OrderCreatedEvent;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {"app.security.jwt.secret=test-only-secret-with-at-least-32-characters", "app.kafka.enabled=true", "spring.kafka.bootstrap-servers=localhost:9092", "spring.kafka.consumer.group-id=ecommerce-integration-app"})
@EnabledIfEnvironmentVariable(named = "RUN_KAFKA_INTEGRATION", matches = "true")
class KafkaIntegrationTest {
    private static final String TOPIC = "order.created";
    @Autowired private KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    @Test
    void brokerTopicProducerAndConsumerWorkWithRealKafka() throws Exception {
        try (AdminClient admin = AdminClient.create(Maps.properties())) {
            assertTrue(admin.listTopics().names().get(10, TimeUnit.SECONDS).contains(TOPIC));
        }
        String group = "e2e-kafka-" + UUID.randomUUID();
        Properties consumerProperties = Maps.consumerProperties(group);
        try (KafkaConsumer<String, OrderCreatedEvent> consumer = new KafkaConsumer<>(consumerProperties)) {
            consumer.subscribe(Set.of(TOPIC));
            consumer.poll(Duration.ofMillis(500));
            OrderCreatedEvent event = OrderCreatedEvent.of(9001L);
            kafkaTemplate.send(TOPIC, String.valueOf(event.orderId()), event).get(10, TimeUnit.SECONDS);
            ConsumerRecord<String, OrderCreatedEvent> received = null;
            long deadline = System.currentTimeMillis() + 15000;
            while (received == null && System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, OrderCreatedEvent> record : consumer.poll(Duration.ofMillis(500))) {
                    if (event.eventId().equals(record.value().eventId())) { received = record; break; }
                }
            }
            assertNotNull(received);
            assertEquals("9001", received.key());
            assertEquals("ORDER_CREATED", received.value().eventType());
        }
    }

    private static final class Maps {
        static Properties properties() { Properties p = new Properties(); p.put("bootstrap.servers", "localhost:9092"); return p; }
        static Properties consumerProperties(String group) { Properties p = new Properties(); p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092"); p.put(ConsumerConfig.GROUP_ID_CONFIG, group); p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"); p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class); p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class); p.put(JsonDeserializer.TRUSTED_PACKAGES, "com.ecommerce.messaging.event"); p.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderCreatedEvent.class.getName()); return p; }
    }
}
