package com.ecommerce.messaging.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "true")
public class KafkaTopicConfig {
    private static final Logger log = LoggerFactory.getLogger(KafkaTopicConfig.class);
    @Bean
    NewTopic orderCreatedTopic(KafkaAppProperties properties) {
        return TopicBuilder.name(properties.getTopic()).partitions(1).replicas(1).build();
    }

    @Bean
    CommonErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler((record, exception) ->
                log.warn("Discarding invalid Kafka message topic={} partition={} offset={}", record.topic(), record.partition(), record.offset()),
                new FixedBackOff(0L, 0L));
    }
}
