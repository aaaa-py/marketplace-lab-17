package ru.lab.marketplace;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import ru.lab.marketplace.events.MarketplaceEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:marketplace-test;DB_CLOSE_DELAY=-1")
@EmbeddedKafka(kraft = true, bootstrapServersProperty = "spring.kafka.bootstrap-servers",
        brokerProperties = "offsets.topic.num.partitions=1",
        topics = {MarketplaceEvent.PRODUCT_PURCHASED, MarketplaceEvent.ACCESS_GRANTED})
@DirtiesContext
class MarketplaceIntegrationTest {
    @Autowired private TestRestTemplate http;
    @Autowired private EmbeddedKafkaBroker broker;
    @Autowired private KafkaTemplate<String, String> kafka;
    @Autowired private ObjectMapper json;

    @Test
    void buysExistingProductAndGrantsAccessThroughKafka() throws Exception {
        var created = http.postForEntity("/api/products", product("499.90"), JsonNode.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long productId = created.getBody().path("id").asLong();
        String productPath = "/api/products/" + productId;
        assertThat(created.getHeaders().getLocation().toString()).isEqualTo(productPath);
        assertThat(get("/api/products").get(0).path("id").asLong()).isEqualTo(productId);
        assertThat(get(productPath).path("version").asText()).isEqualTo("1.0");

        String url = "https://example.com/files/workbook.pdf";
        var file = post(productPath + "/files",
                Map.of("fileName", "workbook.pdf", "fileType", "application/pdf", "url", url));
        assertThat(file.path("fileType").asText()).isEqualTo("application/pdf");
        assertThat(get(productPath + "/files").get(0).has("url")).isFalse();

        long customerId = post("/api/customers",
                Map.of("name", "Анна", "email", "anna@example.com")).path("id").asLong();
        String customerPath = "/api/customers/" + customerId;
        assertThat(get(customerPath + "/access")).isEmpty();
        assertThat(get(customerPath + "/purchases")).isEmpty();

        var purchase = post("/api/purchases", Map.of("customerId", customerId, "productId", productId));
        long purchaseId = purchase.path("id").asLong();
        assertThat(purchase.path("status").asText()).isEqualTo("COMPLETED");
        assertThat(purchase.path("price").decimalValue()).isEqualByComparingTo("499.90");
        assertThat(get(customerPath + "/purchases").get(0).path("id").asLong()).isEqualTo(purchaseId);

        var updated = http.exchange(productPath, HttpMethod.PUT, new HttpEntity<>(product("599.90")),
                JsonNode.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().path("price").decimalValue()).isEqualByComparingTo("599.90");
        assertThat(get("/api/purchases/" + purchaseId).path("price").decimalValue())
                .isEqualByComparingTo("499.90");

        var config = KafkaTestUtils.consumerProps("test-" + UUID.randomUUID(), "false", broker);
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            broker.consumeFromAnEmbeddedTopic(consumer, MarketplaceEvent.ACCESS_GRANTED);
            var accessEvent = KafkaTestUtils.getSingleRecord(
                    consumer, MarketplaceEvent.ACCESS_GRANTED, Duration.ofSeconds(15));
            assertThat(accessEvent.key()).isEqualTo(Long.toString(purchaseId));
            assertThat(json.readTree(accessEvent.value()).path("purchaseId").asLong()).isEqualTo(purchaseId);
        }

        var granted = get(customerPath + "/access").get(0);
        assertThat(granted.path("purchaseId").asLong()).isEqualTo(purchaseId);
        assertThat(granted.path("files").get(0).path("url").asText()).isEqualTo(url);

        var replay = new MarketplaceEvent(purchaseId, customerId, productId,
                OffsetDateTime.parse(purchase.path("purchasedAt").asText()));
        kafka.send(MarketplaceEvent.PRODUCT_PURCHASED, Long.toString(purchaseId),
                json.writeValueAsString(replay)).get(10, TimeUnit.SECONDS);
        long secondPurchaseId = post("/api/purchases",
                Map.of("customerId", customerId, "productId", productId)).path("id").asLong();
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            var access = get(customerPath + "/access");
            assertThat(access).hasSize(2);
            assertThat(access.get(0).path("purchaseId").asLong()).isEqualTo(purchaseId);
            assertThat(access.get(1).path("purchaseId").asLong()).isEqualTo(secondPurchaseId);
        });
    }

    @Test
    void returnsProblemDetailsForInvalidRequests() {
        var invalidPrice = http.postForEntity("/api/products", product("-1.00"), JsonNode.class);
        assertThat(invalidPrice.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalidPrice.getBody().path("errors").has("price"))
                .as("Validation response: %s", invalidPrice.getBody()).isTrue();

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var badJson = http.postForEntity("/api/products", new HttpEntity<>("{", headers), JsonNode.class);
        assertThat(badJson.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badJson.getBody().has("detail")).isTrue();

        var missing = http.getForEntity("/api/products/999999", JsonNode.class);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(missing.getBody().path("detail").asText()).contains("999999");

        var account = Map.of("name", "Иван", "email", "ivan@example.com");
        long customerId = post("/api/customers", account).path("id").asLong();
        var duplicate = http.postForEntity("/api/customers", account, JsonNode.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        var unknownProduct = http.postForEntity("/api/purchases",
                Map.of("customerId", customerId, "productId", 999999), JsonNode.class);
        assertThat(unknownProduct.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        var unknownCustomer = http.postForEntity("/api/purchases",
                Map.of("customerId", 999999, "productId", 1), JsonNode.class);
        assertThat(unknownCustomer.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/customers/" + customerId + "/purchases")).isEmpty();
        assertThat(get("/api/customers/" + customerId + "/access")).isEmpty();
    }

    private Map<String, Object> product(String price) {
        return Map.of("name", "Рабочая тетрадь", "description", "Упражнения по дизайну",
                "category", "Учебные материалы", "price", new BigDecimal(price), "version", "1.0");
    }

    private JsonNode get(String path) {
        var response = http.getForEntity(path, JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private JsonNode post(String path, Object body) {
        var response = http.postForEntity(path, body, JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }
}
