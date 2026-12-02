package ru.example.orders;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import ru.example.orders.OrderModels.Notification;
@Component public class NotificationClient {
 private static final Logger log=LoggerFactory.getLogger(NotificationClient.class); private final RestClient client;
 public NotificationClient(RestClient.Builder builder,@Value("${notifications.url}") String url) {client=builder.baseUrl(url).build();}
 public void send(Notification message) {
   try {client.post().uri("/internal/notifications").body(message).retrieve().toBodilessEntity();}
   catch(RestClientException e) {log.warn("Заказ {} сохранён, но уведомление не отправлено: {}",message.orderId(),e.getMessage());}
 }
}
