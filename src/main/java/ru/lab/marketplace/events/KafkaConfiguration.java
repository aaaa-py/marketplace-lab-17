package ru.lab.marketplace.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods = false)
class KafkaConfiguration {
    @Bean
    KafkaAdmin.NewTopics marketplaceTopics() {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(MarketplaceEvent.PRODUCT_PURCHASED).partitions(1).replicas(1).build(),
                TopicBuilder.name(MarketplaceEvent.ACCESS_GRANTED).partitions(1).replicas(1).build());
    }

    @Bean
    DefaultErrorHandler marketplaceKafkaErrorHandler() {
        var handler = new DefaultErrorHandler(new FixedBackOff(1000, FixedBackOff.UNLIMITED_ATTEMPTS));
        handler.addNotRetryableExceptions(JsonProcessingException.class);
        return handler;
    }
}
