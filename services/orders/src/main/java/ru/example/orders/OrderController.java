package ru.example.orders;
import org.springframework.web.bind.annotation.*;
import ru.example.orders.OrderModels.*;
@RestController @RequestMapping("/api/orders")
public class OrderController {
 private final OrderService orders; private final NotificationClient notifications;
 public OrderController(OrderService orders, NotificationClient notifications) {this.orders=orders; this.notifications=notifications;}
 @PostMapping public OrderResult create(@RequestBody OrderRequest order) {
   OrderResult result=orders.create(order); // транзакция уже завершилась
   notifications.send(new Notification(result.id(),order.name().trim(),result.total()));
   return result;
 }
 @GetMapping("/{id}") public SavedOrder get(@PathVariable long id) {return orders.get(id);}
}
