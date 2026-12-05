package ru.lab.marketplace.purchases;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class PurchaseRepository {
    private final JdbcClient jdbc;

    PurchaseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Customer insertCustomer(String name, String email) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO customer (name, email) VALUES (:name, :email)")
                .param("name", name)
                .param("email", email)
                .update(key, "id");
        return new Customer(key.getKey().longValue(), name, email);
    }

    boolean customerExists(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM customer WHERE id = :id")
                .param("id", id)
                .query(Long.class)
                .single() == 1;
    }

    Purchase insertPurchase(long customerId, long productId, BigDecimal price, OffsetDateTime now) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO purchase (customer_id, product_id, price, purchased_at, status)
                VALUES (:customerId, :productId, :price, :now, 'COMPLETED')
                """)
                .param("customerId", customerId)
                .param("productId", productId)
                .param("price", price)
                .param("now", now)
                .update(key, "id");
        return new Purchase(key.getKey().longValue(), customerId, productId, price, now, "COMPLETED");
    }

    Optional<Purchase> find(long id) {
        return jdbc.sql("SELECT * FROM purchase WHERE id = :id")
                .param("id", id)
                .query(Purchase.class)
                .optional();
    }

    Optional<Purchase> lock(long id) {
        return jdbc.sql("SELECT * FROM purchase WHERE id = :id FOR UPDATE")
                .param("id", id)
                .query(Purchase.class)
                .optional();
    }

    List<Purchase> findPurchases(long customerId) {
        return jdbc.sql("SELECT * FROM purchase WHERE customer_id = :id ORDER BY id")
                .param("id", customerId)
                .query(Purchase.class)
                .list();
    }

    boolean hasAccess(long purchaseId) {
        return jdbc.sql("SELECT COUNT(*) FROM product_access WHERE purchase_id = :id")
                .param("id", purchaseId)
                .query(Long.class)
                .single() == 1;
    }

    void insertAccess(Purchase purchase, OffsetDateTime now) {
        jdbc.sql("""
                INSERT INTO product_access (purchase_id, customer_id, product_id, granted_at)
                VALUES (:purchaseId, :customerId, :productId, :now)
                """)
                .param("purchaseId", purchase.id())
                .param("customerId", purchase.customerId())
                .param("productId", purchase.productId())
                .param("now", now)
                .update();
    }

    List<ProductAccess> findAccess(long customerId) {
        return jdbc.sql("SELECT * FROM product_access WHERE customer_id = :id ORDER BY id")
                .param("id", customerId)
                .query(ProductAccess.class)
                .list();
    }
}
