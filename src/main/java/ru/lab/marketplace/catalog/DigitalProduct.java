package ru.lab.marketplace.catalog;

import java.math.BigDecimal;

record DigitalProduct(long id, String name, String description, String category,
                      BigDecimal price, String version) {
    ProductDto.View view() {
        return new ProductDto.View(id, name, description, category, price, version);
    }
}
