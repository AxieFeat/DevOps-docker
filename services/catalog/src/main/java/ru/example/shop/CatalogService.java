package ru.example.shop;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.example.shop.ShopModels.Product;
@Service
public class CatalogService {
    private final JdbcTemplate db; private final CatalogCache cache;
    public CatalogService(JdbcTemplate db, CatalogCache cache) { this.db=db; this.cache=cache; }
    public List<Product> products() {
        return cache.get().orElseGet(() -> { var products=db.query("SELECT id, name, price FROM products ORDER BY id", (r,n)->new Product(r.getInt("id"),r.getString("name"),r.getInt("price"))); cache.put(products); return products; });
    }
    public Product product(int id) {
        return db.query("SELECT id, name, price FROM products WHERE id = ?", (r,n)->new Product(r.getInt("id"),r.getString("name"),r.getInt("price")), id).stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Товар не найден"));
    }
}
