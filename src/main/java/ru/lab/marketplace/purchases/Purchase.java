package ru.lab.marketplace.purchases;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import ru.lab.marketplace.events.MarketplaceEvent;

record Purchase(long id, long customerId, long productId, BigDecimal price,
                OffsetDateTime purchasedAt, String status) {
    PurchaseDto.View view() {
        return new PurchaseDto.View(id, customerId, productId, price, purchasedAt, status);
    }

    MarketplaceEvent event() {
        return new MarketplaceEvent(id, customerId, productId, purchasedAt);
    }
}
