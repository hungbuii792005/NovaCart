package com.ecommerce.messaging.producer;

import com.ecommerce.messaging.config.KafkaAppProperties;
import com.ecommerce.messaging.event.OrderCreatedEvent;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "true")
public class KafkaOrderEventProducer implements OrderEventProducer {
    private static final Logger log = LoggerFactory.getLogger(KafkaOrderEventProducer.class);
    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;
    private final KafkaAppProperties properties;

    public KafkaOrderEventProducer(KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate, KafkaAppProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(OrderCreatedEvent event) {
        try {
            kafkaTemplate.send(properties.getTopic(), String.valueOf(event.orderId()), event)
                    .whenComplete((result, error) -> {
                        if (error != null) log.warn("Kafka publish failed for orderId={}", event.orderId(), error);
                        else log.info("Kafka order event published topic={} partition={} offset={}", properties.getTopic(), result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                    });
        } catch (RuntimeException exception) {
            log.warn("Kafka publish could not be started for orderId={}; order remains committed", event.orderId(), exception);
        }
    }
}
