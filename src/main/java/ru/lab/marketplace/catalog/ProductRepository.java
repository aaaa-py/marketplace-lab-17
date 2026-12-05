package ru.lab.marketplace.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class ProductRepository {
    private final JdbcClient jdbc;

    ProductRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long insert(ProductDto.Write product) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO digital_product (name, description, category, price, version)
                VALUES (:name, :description, :category, :price, :version)
                """)
                .paramSource(product)
                .update(key, "id");
        return key.getKey().longValue();
    }

    boolean update(long id, ProductDto.Write product) {
        return jdbc.sql("""
                UPDATE digital_product
                SET name = :name, description = :description, category = :category,
                    price = :price, version = :version
                WHERE id = :id
                """)
                .param("id", id)
                .param("name", product.name())
                .param("description", product.description())
                .param("category", product.category())
                .param("price", product.price())
                .param("version", product.version())
                .update() == 1;
    }

    List<DigitalProduct> findAll() {
        return jdbc.sql("SELECT * FROM digital_product ORDER BY id")
                .query(DigitalProduct.class)
                .list();
    }

    Optional<DigitalProduct> find(long id) {
        return jdbc.sql("SELECT * FROM digital_product WHERE id = :id")
                .param("id", id)
                .query(DigitalProduct.class)
                .optional();
    }

    ProductFile insertFile(long productId, ProductDto.AddFile file) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO product_file (product_id, file_name, file_type, url)
                VALUES (:productId, :fileName, :fileType, :url)
                """)
                .param("productId", productId)
                .param("fileName", file.fileName())
                .param("fileType", file.fileType())
                .param("url", file.url())
                .update(key, "id");
        return new ProductFile(
                key.getKey().longValue(), productId, file.fileName(), file.fileType(), file.url());
    }

    List<ProductFile> findFiles(long productId) {
        return jdbc.sql("SELECT * FROM product_file WHERE product_id = :id ORDER BY id")
                .param("id", productId)
                .query(ProductFile.class)
                .list();
    }
}
