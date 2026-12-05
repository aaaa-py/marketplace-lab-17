package ru.lab.marketplace.purchases;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.lab.marketplace.events.MarketplaceEvent;

@Component
class PurchaseEvents {
    private final PurchaseService purchases;
    private final ObjectMapper json;

    PurchaseEvents(PurchaseService purchases, ObjectMapper json) {
        this.purchases = purchases;
        this.json = json;
    }

    @KafkaListener(topics = MarketplaceEvent.PRODUCT_PURCHASED)
    void productPurchased(String payload) throws JsonProcessingException {
        purchases.grantAccess(json.readValue(payload, MarketplaceEvent.class));
    }
}
