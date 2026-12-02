package ru.example.shop;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import ru.example.shop.ShopModels.*;

@RestController
@RequestMapping("/api")
public class ShopController {
    private final ShopService service;
    public ShopController(ShopService service) { this.service = service; }
    @GetMapping("/products")
    public List<Product> products() { return service.products(); }
    @PostMapping("/orders")
    public OrderResult order(@RequestBody Order order) { return service.order(order); }
}
