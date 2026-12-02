# Архитектура интернет-магазина

Магазин позволяет покупателю просмотреть товары, оформить заказ и получить его по номеру. Оплата и доставка не подключены. Основной сценарий: каталог → корзина → имя → заказ → получение заказа. Кэш каталога живёт 60 секунд, цены заказа запрашиваются напрямую из PostgreSQL через Catalog Service.

## C4 Level 1 — Context

Внешние платёжные системы и реальные каналы уведомлений не подключены.

```mermaid
flowchart LR
    user["Покупатель<br/>[Человек]"] -->|"Открывает сайт, оформляет и проверяет заказ по HTTP"| shop["Интернет-магазин<br/>[Программная система]"]
    classDef c fill:#1168bd,stroke:#0b4884,color:white;
    class user,shop c;
```

## C4 Level 2 — Container

```mermaid
flowchart LR
    user["Покупатель"] -->|"HTTP :8080"| gateway
    subgraph shop["Интернет-магазин"]
      gateway["Nginx<br/>Входная точка / reverse proxy"]
      catalog["Catalog Service<br/>Java / Spring Boot<br/>Каталог и сайт"]
      orders["Orders Service<br/>Java / Spring Boot<br/>Заказы"]
      notifications["Notifications Service<br/>Java / Spring Boot<br/>Имитация уведомлений"]
      db[("PostgreSQL 16<br/>Товары и заказы")]
      redis[("Redis 7<br/>Кэш каталога")]
    end
    gateway -->|"HTTP: /, /api/products"| catalog
    gateway -->|"HTTP: /api/orders"| orders
    gateway -->|"HTTP: /api/notifications/status"| notifications
    orders -->|"HTTP: актуальная цена товара"| catalog
    orders -->|"HTTP: уведомление после сохранения"| notifications
    catalog -->|"SQL / JDBC: товары"| db
    catalog -->|"Чтение и запись каталога"| redis
    orders -->|"SQL / JDBC: заказы"| db
    classDef c fill:#1168bd,stroke:#0b4884,color:white;
    class gateway,catalog,orders,notifications,db,redis c;
```

Nginx принимает HTTP-запросы и маршрутизирует их к сервисам. Catalog Service отдаёт сайт и каталог, Orders Service оформляет и выдаёт заказы, Notifications Service имитирует уведомление записью в лог. PostgreSQL хранит товары и заказы в одном томе; Redis хранит временный кэш каталога. Сервисы изолированы в контейнерах и обмениваются запросами HTTP. Внутренние маршруты не опубликованы через Nginx.

## C4 Level 3 — Component: Orders Service

```mermaid
flowchart LR
    gateway["Nginx"]
    catalog["Catalog Service<br/>HTTP"]
    notifications["Notifications Service<br/>HTTP"]
    db[("PostgreSQL")]
    subgraph api["Orders Service: компоненты"]
      controller["OrderController<br/>REST API"]
      service["OrderService<br/>Проверка и сохранение"]
      jdbc["JdbcTemplate<br/>SQL-запросы"]
      notifier["NotificationClient<br/>HTTP-клиент"]
    end
    gateway -->|"HTTP"| controller
    controller -->|"Создать / получить"| service
    controller -->|"После сохранения"| notifier
    service -->|"HTTP: актуальная цена"| catalog
    service -->|"SQL"| jdbc
    jdbc -->|"JDBC"| db
    notifier -->|"HTTP"| notifications
    classDef c fill:#1168bd,stroke:#0b4884,color:white;
    class gateway,catalog,notifications,db,controller,service,jdbc,notifier c;
```

OrderController принимает запросы и после успешной транзакции вызывает NotificationClient. OrderService проверяет заказ, получает актуальную цену у Catalog Service и записывает заказ и позиции через JdbcTemplate в одной транзакции. Если Notifications Service недоступен, заказ остаётся сохранён, ошибка фиксируется в логе; повторная доставка уведомления не реализована.

## Redis и сохранность данных

Каталог читается чаще, чем меняется, поэтому Redis уменьшает число обращений к PostgreSQL. При недоступности Redis каталог читается из базы. При ручном изменении товара подождите 60 секунд или выполните `docker compose exec redis redis-cli DEL shop:catalog:v1`. Цена заказа запрашивается у Catalog Service без кэша. В случае остановки Catalog Service оформить заказ нельзя; при недоступности Notifications Service сохранённый заказ не теряется.

Исходники диаграмм Mermaid `.mmd` и PNG-экспорт находятся рядом с этим файлом.
