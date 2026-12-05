package ru.lab.marketplace.catalog;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {
    private final ProductService products;

    ProductController(ProductService products) {
        this.products = products;
    }

    @PostMapping
    ResponseEntity<ProductDto.View> create(@Valid @RequestBody ProductDto.Write request) {
        var product = products.create(request);
        return ResponseEntity.created(URI.create("/api/products/" + product.id())).body(product);
    }

    @GetMapping
    List<ProductDto.View> list() {
        return products.list();
    }

    @GetMapping("/{id}")
    ProductDto.View get(@PathVariable long id) {
        return products.get(id);
    }

    @PutMapping("/{id}")
    ProductDto.View update(@PathVariable long id, @Valid @RequestBody ProductDto.Write request) {
        return products.update(id, request);
    }

    @GetMapping("/{id}/files")
    List<ProductDto.FileView> files(@PathVariable long id) {
        return products.files(id);
    }

    @PostMapping("/{id}/files")
    @ResponseStatus(HttpStatus.CREATED)
    ProductDto.FileView addFile(@PathVariable long id, @Valid @RequestBody ProductDto.AddFile request) {
        return products.addFile(id, request);
    }
}
