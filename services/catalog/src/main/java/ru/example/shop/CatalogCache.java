package ru.example.shop;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import ru.example.shop.ShopModels.Product;

@Component
public class CatalogCache {
    private static final Logger log = LoggerFactory.getLogger(CatalogCache.class);
    private static final String KEY = "shop:catalog:v1";
    private static final Duration TTL = Duration.ofSeconds(60);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    public CatalogCache(StringRedisTemplate redis, ObjectMapper json) { this.redis = redis; this.json = json; }

    public Optional<List<Product>> get() {
        try {
            String value = redis.opsForValue().get(KEY);
            return value == null ? Optional.empty() : Optional.of(json.readValue(value, new TypeReference<List<Product>>() {}));
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Кэш каталога недоступен; используем PostgreSQL: {}", e.getMessage());
            return Optional.empty();
        }
    }
    public void put(List<Product> products) {
        try {
            redis.opsForValue().set(KEY, json.writeValueAsString(products), TTL);
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("Не удалось записать кэш каталога: {}", e.getMessage());
        }
    }
}
