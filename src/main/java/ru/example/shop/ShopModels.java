package ru.example.shop;

import java.util.List;

public final class ShopModels {
    private ShopModels() {}
    public record Product(int id, String name, int price) {}
    public record Order(String name, List<OrderItem> items) {}
    public record OrderItem(int productId, int quantity) {}
    public record OrderResult(String message, long total) {}
}
