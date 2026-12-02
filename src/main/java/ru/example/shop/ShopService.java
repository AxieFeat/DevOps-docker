package ru.example.shop;

import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.example.shop.ShopModels.*;

@Service
public class ShopService {
    private final ShopRepository repository;
    private final CatalogCache cache;
    public ShopService(ShopRepository repository, CatalogCache cache) { this.repository = repository; this.cache = cache; }

    public List<Product> products() {
        return cache.get().orElseGet(() -> {
            List<Product> products = repository.findProducts();
            cache.put(products);
            return products;
        });
    }

    @Transactional
    public OrderResult order(Order order) {
        if (order == null || order.name() == null || order.name().isBlank() || order.name().trim().length() > 100
                || order.items() == null || order.items().isEmpty() || order.items().size() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите имя и добавьте товары");
        long total = 0;
        List<Product> selected = new ArrayList<>();
        for (OrderItem item : order.items()) {
            if (item == null || item.quantity() < 1 || item.quantity() > 100)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверное количество товара");
            // Цены заказа всегда читаются из PostgreSQL, а не из кэша каталога.
            Product product = repository.findProduct(item.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Товар не найден"));
            selected.add(product);
            total += (long) product.price() * item.quantity();
        }
        long orderId = repository.createOrder(order.name().trim(), total);
        for (int i = 0; i < selected.size(); i++) repository.addItem(orderId, selected.get(i), order.items().get(i).quantity());
        return new OrderResult("Спасибо, " + order.name().trim() + "! Ваш заказ оформлен.", total);
    }
}
