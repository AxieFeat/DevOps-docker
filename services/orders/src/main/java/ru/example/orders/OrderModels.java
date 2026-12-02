package ru.example.orders;
import java.util.List;
public final class OrderModels {
 private OrderModels() {}
 public record Product(int id, String name, int price) {}
 public record OrderRequest(String name, List<OrderItem> items) {}
 public record OrderItem(int productId, int quantity) {}
 public record OrderResult(long id, String message, long total) {}
 public record SavedItem(int productId, String name, int price, int quantity) {}
 public record SavedOrder(long id, String name, long total, List<SavedItem> items) {}
 public record Notification(long orderId, String customerName, long total) {}
}
