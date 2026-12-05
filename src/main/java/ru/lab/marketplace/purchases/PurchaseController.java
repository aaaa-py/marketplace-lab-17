package ru.lab.marketplace.purchases;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class PurchaseController {
    private final PurchaseService purchases;

    PurchaseController(PurchaseService purchases) {
        this.purchases = purchases;
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    PurchaseDto.CustomerView register(@Valid @RequestBody PurchaseDto.NewCustomer request) {
        return purchases.register(request);
    }

    @PostMapping("/purchases")
    ResponseEntity<PurchaseDto.View> purchase(@Valid @RequestBody PurchaseDto.Create request) {
        var purchase = purchases.purchase(request);
        return ResponseEntity.created(URI.create("/api/purchases/" + purchase.id())).body(purchase);
    }

    @GetMapping("/purchases/{id}")
    PurchaseDto.View get(@PathVariable long id) {
        return purchases.get(id);
    }

    @GetMapping("/customers/{id}/purchases")
    List<PurchaseDto.View> history(@PathVariable long id) {
        return purchases.history(id);
    }

    @GetMapping("/customers/{id}/access")
    List<PurchaseDto.AccessView> access(@PathVariable long id) {
        return purchases.access(id);
    }
}
