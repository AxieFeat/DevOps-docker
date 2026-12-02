# Интернет-магазин — финальный проект

Покупатель просматривает каталог, добавляет товары в корзину, оформляет заказ и может получить заказ по номеру. Система состоит из трёх отдельных Spring Boot-сервисов, PostgreSQL, Redis и Nginx. Оплата и доставка не реализованы.

## Архитектура

```mermaid
flowchart LR
  user[Покупатель] --> nginx[Nginx: входная точка]
  nginx --> catalog[Catalog Service]
  nginx --> orders[Orders Service]
  nginx --> notifications[Notifications Service]
  orders -->|HTTP: цена| catalog
  orders -->|HTTP: уведомление| notifications
  catalog --> db[(PostgreSQL)]
  orders --> db
  catalog --> redis[(Redis)]
```

Три уровня C4, описание и PNG: [docs/architecture/architecture.md](docs/architecture/architecture.md).

| Сервис | Назначение | API |
| --- | --- | --- |
| catalog | Каталог, сайт и кэш | `GET /api/products`; внутренний `GET /internal/products/{id}` |
| orders | Проверка, сохранение и получение заказа | `POST /api/orders`, `GET /api/orders/{id}` |
| notifications | Имитация уведомления в логе | `GET /api/notifications/status`; внутренний `POST /internal/notifications` |
| nginx | Входная точка и маршрутизация HTTP | Порт 8080 |
| db | PostgreSQL, товары и заказы | Доступ внутри сети Compose |
| redis | Кэш каталога на 60 секунд | Доступ внутри сети Compose |

Технологии: Java 17, Spring Boot, Spring JDBC, Redis, PostgreSQL 16, Nginx, Docker и Docker Compose. Внутренние API не публикуются через Nginx. Каждый Java-сервис имеет отдельную папку, API и Dockerfile.

## Запуск

Запустите Docker Desktop с Linux-контейнерами и в корне проекта выполните:

```bash
docker compose up --build -d
docker compose ps
```

Откройте http://localhost:8080. При первой сборке загружаются зависимости Maven. Для другого порта задайте `SHOP_PORT`, а для пароля базы — `POSTGRES_PASSWORD` до первого создания тома. Пароль по умолчанию `shop` предназначен только для локального примера. После создания тома изменение переменной не меняет пароль в самой базе.

Данные PostgreSQL сохраняются в Compose-томе `db_data`, использующем прежний том `simple-shop_postgres_data`, чтобы сохранить данные предыдущей версии. `docker compose down` останавливает сервисы, не удаляя данные. `docker compose down -v` удалит том и все сохранённые данные. Для просмотра логов: `docker compose logs -f catalog orders notifications`.

## Проверка API

Примеры используют `curl` в bash или `curl.exe` в PowerShell. Номер заказа `id` из ответа подставьте в следующий запрос.

```bash
curl http://localhost:8080/api/products
curl http://localhost:8080/api/notifications/status
curl -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d '{"name":"Demo","items":[{"productId":1,"quantity":2}]}'
curl http://localhost:8080/api/orders/1
docker compose logs notifications
```

В PowerShell тело JSON удобнее передавать через `Invoke-RestMethod`:

```powershell
$body = @{name='Demo'; items=@(@{productId=1; quantity=2})} | ConvertTo-Json -Depth 4
$order = Invoke-RestMethod http://localhost:8080/api/orders -Method Post -ContentType 'application/json' -Body $body
Invoke-RestMethod "http://localhost:8080/api/orders/$($order.id)"
```

Для проверки сохранности выполните `docker compose down`, затем `docker compose up -d` и снова запросите тот же номер заказа. Catalog Service получает каталог из Redis или PostgreSQL. При отказе Redis он возвращается к PostgreSQL; при оформлении заказа цена всегда запрашивается непосредственно из базы через HTTP-запрос к каталогу. Уведомление лишь записывается в лог, а ошибка его отправки не отменяет сохранённый заказ.

Подтверждение фактической проверки находится в `docs/verification.md`.

Каждый сервис собирается из собственной папки в `services/`: там находятся его исходники, `pom.xml` и Dockerfile. Корневой `docker-compose.yml` собирает и запускает все сервисы.

