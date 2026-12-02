package ru.example.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;

@SpringBootApplication
@RestController
@RequestMapping("/api")
public class ShopApplication {
    private final JdbcTemplate db;

    public ShopApplication(JdbcTemplate db) { this.db = db; }
    public static void main(String[] args) { SpringApplication.run(ShopApplication.class, args); }

    @GetMapping("/products")
    public List<Product> products() {
        return db.query("SELECT id, name, price FROM products ORDER BY id",
                (rs, row) -> new Product(rs.getInt("id"), rs.getString("name"), rs.getInt("price")));
    }

    @PostMapping("/orders")
    @Transactional
    public OrderResult order(@RequestBody Order order) {
        if (order == null || order.name() == null || order.name().isBlank() || order.name().trim().length() > 100
                || order.items() == null || order.items().isEmpty() || order.items().size() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите имя и добавьте товары");
        long total = 0;
        List<Product> selected = new ArrayList<>();
        for (OrderItem item : order.items()) {
            if (item == null || item.quantity() < 1 || item.quantity() > 100)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверное количество товара");
            List<Product> matches = db.query("SELECT id, name, price FROM products WHERE id = ?",
                    (rs, row) -> new Product(rs.getInt("id"), rs.getString("name"), rs.getInt("price")), item.productId());
            if (matches.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Товар не найден");
            Product product = matches.get(0);
            selected.add(product);
            total += (long) product.price() * item.quantity();
        }
        Long orderId = db.queryForObject("INSERT INTO orders (customer_name, total) VALUES (?, ?) RETURNING id",
                Long.class, order.name().trim(), total);
        for (int i = 0; i < selected.size(); i++) {
            Product product = selected.get(i);
            db.update("INSERT INTO order_items (order_id, product_id, product_name, price, quantity) VALUES (?, ?, ?, ?, ?)",
                    orderId, product.id(), product.name(), product.price(), order.items().get(i).quantity());
        }
        return new OrderResult("Спасибо, " + order.name().trim() + "! Ваш заказ оформлен.", total);
    }

    record Product(int id, String name, int price) {}
    record Order(String name, List<OrderItem> items) {}
    record OrderItem(int productId, int quantity) {}
    record OrderResult(String message, long total) {}
}
