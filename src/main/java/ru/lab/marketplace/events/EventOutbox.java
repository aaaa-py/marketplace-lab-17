package ru.lab.marketplace.events;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EventOutbox {
    private final JdbcClient jdbc;
    private final ObjectMapper json;
    private final KafkaTemplate<String, String> kafka;

    EventOutbox(JdbcClient jdbc, ObjectMapper json, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.json = json;
        this.kafka = kafka;
    }

    public void enqueue(String topic, MarketplaceEvent event) {
        jdbc.sql("""
                INSERT INTO outbox_event (topic, message_key, payload)
                VALUES (:topic, :key, :payload)
                """)
                .param("topic", topic)
                .param("key", Long.toString(event.purchaseId()))
                .param("payload", serialize(event))
                .update();
    }

    @Scheduled(fixedDelay = 500)
    @Transactional
    void publishNext() {
        jdbc.sql("SELECT * FROM outbox_event ORDER BY id LIMIT 1 FOR UPDATE")
                .query(PendingEvent.class)
                .optional()
                .ifPresent(this::publish);
    }

    private void publish(PendingEvent event) {
        try {
            kafka.send(event.topic(), event.messageKey(), event.payload()).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Outbox publication interrupted", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Kafka did not confirm event " + event.id(), exception);
        }

        jdbc.sql("DELETE FROM outbox_event WHERE id = :id").param("id", event.id()).update();
    }

    private String serialize(MarketplaceEvent event) {
        try {
            return json.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize marketplace event", exception);
        }
    }

    private record PendingEvent(long id, String topic, String messageKey, String payload) {}
}
