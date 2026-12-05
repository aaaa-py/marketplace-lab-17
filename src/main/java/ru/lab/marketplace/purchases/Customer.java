package ru.lab.marketplace.purchases;

record Customer(long id, String name, String email) {
    PurchaseDto.CustomerView view() {
        return new PurchaseDto.CustomerView(id, name, email);
    }
}
