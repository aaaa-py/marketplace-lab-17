package ru.lab.marketplace.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private final ProductRepository products;

    ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    ProductDto.View create(ProductDto.Write request) {
        return get(products.insert(request));
    }

    List<ProductDto.View> list() {
        return products.findAll().stream().map(DigitalProduct::view).toList();
    }

    ProductDto.View get(long id) {
        return requireProduct(id).view();
    }

    @Transactional
    ProductDto.View update(long id, ProductDto.Write request) {
        if (!products.update(id, request)) {
            throw notFound(id);
        }
        return get(id);
    }

    ProductDto.FileView addFile(long id, ProductDto.AddFile request) {
        requireProduct(id);
        return products.insertFile(id, request).view();
    }

    List<ProductDto.FileView> files(long id) {
        requireProduct(id);
        return products.findFiles(id).stream().map(ProductFile::view).toList();
    }

    public BigDecimal currentPrice(long id) {
        return requireProduct(id).price();
    }

    public List<ProductDto.DownloadFile> downloadFiles(long id) {
        return products.findFiles(id).stream().map(ProductFile::download).toList();
    }

    private DigitalProduct requireProduct(long id) {
        return products.find(id).orElseThrow(() -> notFound(id));
    }

    private ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Товар " + id + " не найден.");
    }
}
