package ru.example.shop;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.example.shop.ShopModels.Product;

@Repository
public class ShopRepository {
    private final JdbcTemplate db;
    public ShopRepository(JdbcTemplate db) { this.db = db; }
    public List<Product> findProducts() {
        return db.query("SELECT id, name, price FROM products ORDER BY id",
                (rs, row) -> new Product(rs.getInt("id"), rs.getString("name"), rs.getInt("price")));
    }
    public Optional<Product> findProduct(int id) {
        return db.query("SELECT id, name, price FROM products WHERE id = ?",
                (rs, row) -> new Product(rs.getInt("id"), rs.getString("name"), rs.getInt("price")), id).stream().findFirst();
    }
    public Long createOrder(String name, long total) {
        return db.queryForObject("INSERT INTO orders (customer_name, total) VALUES (?, ?) RETURNING id", Long.class, name, total);
    }
    public void addItem(long orderId, Product product, int quantity) {
        db.update("INSERT INTO order_items (order_id, product_id, product_name, price, quantity) VALUES (?, ?, ?, ?, ?)",
                orderId, product.id(), product.name(), product.price(), quantity);
    }
}
