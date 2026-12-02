# Архитектура интернет-магазина

Магазин показывает покупателям каталог, позволяет собрать корзину и оформить заказ. Сайт работает в браузере; данные товаров и заказов хранятся в PostgreSQL. Оплата и доставка не подключены.

**Основной сценарий:** покупатель выбирает товары и вводит имя. Сервер проверяет товары и количество, берёт актуальные цены из PostgreSQL, рассчитывает стоимость и сохраняет заказ и его позиции в одной транзакции.

## C4 Level 1 — Context

Внешние платёжные и другие системы не подключены. PostgreSQL и Redis — внутренние контейнеры, поэтому показаны на уровнях 2 и 3.

```mermaid
flowchart LR
    user["Покупатель<br/>[Человек]<br/>Выбирает товары и оформляет заказ"]
    shop["Интернет-магазин<br/>[Программная система]<br/>Показывает каталог и принимает заказы"]
    user -->|"Открывает сайт, добавляет товары,<br/>отправляет заказ по HTTP"| shop
    classDef person fill:#08427b,stroke:#052e56,color:#fff;
    classDef system fill:#1168bd,stroke:#0b4884,color:#fff;
    class user person;
    class shop system;
```

## C4 Level 2 — Container

```mermaid
flowchart LR
    user["Покупатель<br/>[Человек]"]
    subgraph system["Интернет-магазин — граница системы"]
      browser["Веб-сайт<br/>[HTML, CSS, JavaScript]<br/>Каталог и корзина в браузере"]
      nginx["Nginx<br/>[Входная точка / reverse proxy]<br/>Передаёт HTTP-запросы приложению"]
      api["Магазин API<br/>[Java, Spring Boot]<br/>Каталог и оформление заказов"]
      db[("PostgreSQL<br/>[База данных]<br/>Товары и заказы")]
      cache[("Redis cache<br/>[Кэш]<br/>Каталог товаров, TTL 60 секунд")]
    end
    user -->|"Пользуется"| browser
    browser -->|"HTTP: страница и API"| nginx
    nginx -->|"HTTP"| api
    api -->|"SQL / JDBC: читает и записывает"| db
    api -->|"Читает и записывает каталог"| cache
    classDef person fill:#08427b,stroke:#052e56,color:#fff;
    classDef container fill:#1168bd,stroke:#0b4884,color:#fff;
    class user person;
    class browser,nginx,api,db,cache container;
```

Nginx — единая входная точка и обратный прокси; он передаёт запросы Spring Boot, который отдаёт и статические файлы. Авторизация и балансировка нагрузки не настроены. PostgreSQL хранит товары и заказы в постоянном Docker-томе. Redis хранит временный кэш каталога.

## C4 Level 3 — Component

```mermaid
flowchart LR
    nginx["Nginx<br/>[Входная точка]"]
    subgraph service["Магазин API — граница Spring Boot приложения"]
      controller["ShopController<br/>[REST controller]<br/>GET /products; POST /orders"]
      serviceLayer["ShopService<br/>[Сервис]<br/>Каталог, проверка и оформление заказа"]
      repository["ShopRepository<br/>[JDBC]<br/>Товары и запись заказов"]
      cacheClient["CatalogCache<br/>[Redis client]<br/>Кэш каталога, TTL 60 секунд"]
    end
    db[("PostgreSQL<br/>[База данных]")]
    cache[("Redis cache<br/>[Кэш]")]
    nginx -->|"HTTP"| controller
    controller -->|"Передаёт запрос"| serviceLayer
    serviceLayer -->|"Получает товары, сохраняет заказ"| repository
    serviceLayer -->|"Получает и сохраняет каталог"| cacheClient
    repository -->|"SQL / JDBC"| db
    cacheClient -->|"Чтение и запись"| cache
    classDef actual fill:#1168bd,stroke:#0b4884,color:#fff;
    class nginx,controller,serviceLayer,repository,cacheClient,db,cache actual;
```

`ShopController` принимает HTTP-запросы, `ShopService` содержит логику каталога и заказов, `ShopRepository` работает с PostgreSQL через JDBC, а `CatalogCache` — с Redis.

## Зачем Redis

Каталог читается чаще, чем меняется, поэтому Redis уменьшает число обращений к PostgreSQL. Кэш действует 60 секунд. При недоступности Redis каталог читается из PostgreSQL. Цены для оформления заказа всегда берутся из PostgreSQL. При ручном изменении товара можно подождать истечения TTL либо удалить ключ `shop:catalog:v1` командой `docker compose exec redis redis-cli DEL shop:catalog:v1`.

## Запросы и данные

- `GET /api/products` возвращает каталог: приложение сначала проверяет Redis, а при отсутствии записи или недоступности кэша читает PostgreSQL и пытается заполнить кэш.
- `POST /api/orders` принимает имя и позиции заказа; приложение проверяет данные и сохраняет заказ и позиции в транзакции. Для расчёта оно запрашивает цены непосредственно в PostgreSQL.
- Корзина хранится в памяти страницы и очищается при обновлении. Таблицы `products`, `orders` и `order_items` создаются при запуске приложения; начальные товары добавляются, если их идентификаторы отсутствуют.

## Развёртывание

Docker Compose запускает `nginx`, `app`, `db` и `redis`. Наружу опубликован только порт Nginx `8080`; PostgreSQL и Redis доступны внутри сети Compose. Приложение ожидает готовности PostgreSQL; Redis необязателен для обработки запросов. Сейчас настроен HTTP; TLS, авторизация и балансировка нагрузки не настроены.

## Файлы и просмотр

Файлы `.mmd` — редактируемые источники Mermaid; эти же схемы встроены в данный Markdown. Экспортированные PNG находятся рядом.


