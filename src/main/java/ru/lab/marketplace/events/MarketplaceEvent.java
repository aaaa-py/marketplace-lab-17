package ru.lab.marketplace.events;

import java.time.OffsetDateTime;

public record MarketplaceEvent(long purchaseId, long customerId, long productId,
                               OffsetDateTime occurredAt) {
    public static final String PRODUCT_PURCHASED = "marketplace.product-purchased";
    public static final String ACCESS_GRANTED = "marketplace.access-granted";
}
