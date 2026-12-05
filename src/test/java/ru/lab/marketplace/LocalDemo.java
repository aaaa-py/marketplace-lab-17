package ru.lab.marketplace;

import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;

public final class LocalDemo {
    public static void main(String[] args) {
        var broker = new EmbeddedKafkaKraftBroker(1, 1)
                .brokerListProperty("spring.kafka.bootstrap-servers")
                .brokerProperties(Map.of("offsets.topic.num.partitions", "1"));
        broker.afterPropertiesSet();
        var application = new SpringApplication(MarketplaceApplication.class);
        application.setRegisterShutdownHook(false);
        try {
            var context = application.run("--spring.datasource.url=jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    context.close();
                } finally {
                    broker.destroy();
                }
            }, "marketplace-demo-shutdown"));
        } catch (RuntimeException | Error exception) {
            broker.destroy();
            throw exception;
        }
    }
}
