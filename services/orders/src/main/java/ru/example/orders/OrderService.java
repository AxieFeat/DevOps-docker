package ru.example.orders;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import ru.example.orders.OrderModels.*;
@Service public class OrderService {
 private final JdbcTemplate db; private final RestClient catalog;
 public OrderService(JdbcTemplate db,RestClient.Builder builder,@Value("${catalog.url}") String url) {this.db=db; this.catalog=builder.baseUrl(url).build();}
 @Transactional public OrderResult create(OrderRequest order) {
   if(order==null || order.name()==null || order.name().isBlank() || order.name().trim().length()>100 || order.items()==null || order.items().isEmpty() || order.items().size()>100)
     throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Укажите имя и добавьте товары");
   List<Product> products=new ArrayList<>(); long total=0;
   for(OrderItem item: order.items()) {
     if(item==null || item.quantity()<1 || item.quantity()>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Неверное количество товара");
     Product p;
     try { p=catalog.get().uri("/internal/products/{id}",item.productId()).retrieve().body(Product.class); }
     catch(HttpClientErrorException.NotFound e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Товар не найден"); }
     catch(RestClientException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Каталог недоступен",e); }
     if(p==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Каталог вернул пустой ответ");
     products.add(p); total+=(long)p.price()*item.quantity();
   }
   Long id=db.queryForObject("INSERT INTO orders (customer_name,total) VALUES (?,?) RETURNING id",Long.class,order.name().trim(),total);
   for(int i=0;i<products.size();i++) { Product p=products.get(i); db.update("INSERT INTO order_items (order_id,product_id,product_name,price,quantity) VALUES (?,?,?,?,?)",id,p.id(),p.name(),p.price(),order.items().get(i).quantity()); }
   return new OrderResult(id,"Спасибо, "+order.name().trim()+"! Ваш заказ оформлен.",total);
 }
 public SavedOrder get(long id) {
   var result=db.query("SELECT id,customer_name,total FROM orders WHERE id=?",(r,n)->new SavedOrder(r.getLong("id"),r.getString("customer_name"),r.getLong("total"),List.of()),id);
   if(result.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Заказ не найден");
   var items=db.query("SELECT product_id,product_name,price,quantity FROM order_items WHERE order_id=? ORDER BY id",(r,n)->new SavedItem(r.getInt("product_id"),r.getString("product_name"),r.getInt("price"),r.getInt("quantity")),id);
   var o=result.get(0); return new SavedOrder(o.id(),o.name(),o.total(),items);
 }
}
