package ru.example.shop;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.example.shop.ShopModels.Product;
@RestController
public class CatalogController {
    private final CatalogService service;
    public CatalogController(CatalogService service) { this.service = service; }
    @GetMapping("/api/products") public List<Product> products() { return service.products(); }
    // Этот маршрут предназначен только для внутренней сети; Nginx его не публикует.
    @GetMapping("/internal/products/{id}") public Product product(@PathVariable int id) {
        return service.product(id);
    }
}
