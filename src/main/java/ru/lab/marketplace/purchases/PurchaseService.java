package ru.lab.marketplace.purchases;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.lab.marketplace.catalog.ProductService;
import ru.lab.marketplace.events.EventOutbox;
import ru.lab.marketplace.events.MarketplaceEvent;

@Service
class PurchaseService {
    private final PurchaseRepository purchases;
    private final ProductService products;
    private final EventOutbox outbox;

    PurchaseService(PurchaseRepository purchases, ProductService products, EventOutbox outbox) {
        this.purchases = purchases;
        this.products = products;
        this.outbox = outbox;
    }

    PurchaseDto.CustomerView register(PurchaseDto.NewCustomer request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        try {
            return purchases.insertCustomer(request.name(), email).view();
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Этот email уже зарегистрирован.");
        }
    }

    @Transactional
    PurchaseDto.View purchase(PurchaseDto.Create request) {
        requireCustomer(request.customerId());
        var price = products.currentPrice(request.productId());
        var purchase = purchases.insertPurchase(request.customerId(), request.productId(), price, now());
        outbox.enqueue(MarketplaceEvent.PRODUCT_PURCHASED, purchase.event());
        return purchase.view();
    }

    PurchaseDto.View get(long id) {
        return purchases.find(id).map(Purchase::view).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Покупка " + id + " не найдена."));
    }

    List<PurchaseDto.View> history(long customerId) {
        requireCustomer(customerId);
        return purchases.findPurchases(customerId).stream().map(Purchase::view).toList();
    }

    List<PurchaseDto.AccessView> access(long customerId) {
        requireCustomer(customerId);
        return purchases.findAccess(customerId).stream()
                .map(access -> access.view(products.downloadFiles(access.productId())))
                .toList();
    }

    @Transactional
    void grantAccess(MarketplaceEvent event) {
        var purchase = purchases.lock(event.purchaseId())
                .filter(value -> value.event().equals(event))
                .orElse(null);
        if (purchase == null || purchases.hasAccess(purchase.id())) {
            return;
        }

        var grantedAt = now();
        purchases.insertAccess(purchase, grantedAt);
        outbox.enqueue(MarketplaceEvent.ACCESS_GRANTED,
                new MarketplaceEvent(purchase.id(), purchase.customerId(), purchase.productId(), grantedAt));
    }

    private void requireCustomer(long id) {
        if (!purchases.customerExists(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Клиент " + id + " не найден.");
        }
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
