package ru.example.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@SpringBootApplication
@RestController
@RequestMapping("/api")
public class ShopApplication {
    private final List<Product> products = List.of(
            new Product(1, "Кружка", 500), new Product(2, "Футболка", 1200), new Product(3, "Блокнот", 350));

    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
    }

    @GetMapping("/products")
    public List<Product> products() {
        return products;
    }

    @PostMapping("/orders")
    public OrderResult order(@RequestBody Order order) {
        if (order == null || order.name() == null || order.name().isBlank() || order.items() == null || order.items().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите имя и добавьте товары");
        long total = 0;
        for (OrderItem item : order.items()) {
            if (item == null || item.quantity() < 1 || item.quantity() > 100)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверное количество товара");
            Product product = products.stream().filter(p -> p.id() == item.productId()).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Товар не найден"));
            total += (long) product.price() * item.quantity();
        }
        return new OrderResult("Спасибо, " + order.name().trim() + "! Ваш заказ оформлен.", total);
    }

    record Product(int id, String name, int price) {
    }

    record Order(String name, List<OrderItem> items) {
    }

    record OrderItem(int productId, int quantity) {
    }

    record OrderResult(String message, long total) {
    }
}
