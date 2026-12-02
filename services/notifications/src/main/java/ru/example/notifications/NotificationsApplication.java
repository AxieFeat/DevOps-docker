package ru.example.notifications;
import org.slf4j.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@SpringBootApplication @RestController public class NotificationsApplication {
 private static final Logger log=LoggerFactory.getLogger(NotificationsApplication.class);
 public static void main(String[] args) {SpringApplication.run(NotificationsApplication.class,args);}
 public record Notification(long orderId,String customerName,long total) {}
 @PostMapping("/internal/notifications") public Map<String,String> notify(@RequestBody Notification n) {
   log.info("Имитация уведомления: заказ={}, покупатель={}, сумма={}",n.orderId(),n.customerName(),n.total());
   return Map.of("status","logged");
 }
 @GetMapping("/api/notifications/status") public Map<String,String> status() {return Map.of("status","ok");}
}
