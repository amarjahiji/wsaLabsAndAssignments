# Online Library – Microservices with Docker

Three independent microservices, each with its own database instance, run together with Docker Compose.

| Service         | Language / framework       | Database   | API base path | Host port |
|-----------------|----------------------------|------------|---------------|-----------|
| catalog-service | Python 3.12, Flask         | PostgreSQL 17 (`catalog-db`) | `/catalog` | 5001 |
| user-service    | Python 3.12, Flask         | MongoDB 8 (`user-db`)        | `/users`   | 5002 |
| order-service   | PHP 8.3, Apache            | MySQL 8.4 (`order-db`)       | `/orders`  | 8080 |

## Separation of services and data

- Every service has its own database container, database name, user and password. No credentials are shared.
- Each database sits on a private network (`catalog-net`, `user-net`, `order-net`) together with only its own service.
  Databases are not attached to `library-net` and do not publish ports to the host, so the only way to reach a
  service's data is through that service's API.
- `library-net` carries service-to-service traffic. The order service uses it to check, over HTTP, that the user
  and the book of an order exist before saving it. `orders.user_id` and `orders.book_id` are therefore plain
  columns, not foreign keys.
- Each database stores its data in a named volume (`catalog-db-data`, `user-db-data`, `order-db-data`), so data
  survives `docker compose down` and container rebuilds.

## Project structure

- `docker-compose.yml`: all six containers, the networks and the volumes
- `catalog-service/`: `app.py` (Flask API), `requirements.txt`, `Dockerfile`, `db/init.sql` (`books` table)
- `user-service/`: `app.py` (Flask API), `requirements.txt`, `Dockerfile`. MongoDB needs no schema; the service
  creates the unique index on `email` when it starts.
- `order-service/`: `public/index.php` (routing), `src/` (OrderService, OrderRepository, ServiceClient, Database), `apache.conf`, `Dockerfile`, `db/init.sql` (`orders` table)
- `docs/screenshots/`: testing evidence

The order service only needs PHP's bundled `pdo_mysql` and `curl` extensions, so it has no Composer manifest; the
Dockerfile installs `pdo_mysql`.

## Setup

Requirements: Docker Engine with the Compose plugin (Docker Desktop includes both).

### 1. Environment variables

Create a file named `.env` next to `docker-compose.yml` and set your own passwords:

```
CATALOG_PORT=5001
USER_PORT=5002
ORDER_PORT=8080

CATALOG_DB_NAME=catalog
CATALOG_DB_USER=catalog_svc
CATALOG_DB_PASS=change-me-catalog

USER_DB_NAME=users
USER_DB_USER=user_svc
USER_DB_PASS=change-me-users

ORDER_DB_NAME=orders
ORDER_DB_USER=order_svc
ORDER_DB_PASS=change-me-orders
ORDER_DB_ROOT_PASS=change-me-orders-root
```

`.env` is ignored by git. Compose refuses to start if a required variable is missing.

| Variable | Used by | Purpose |
|----------|---------|---------|
| `CATALOG_DB_NAME`, `CATALOG_DB_USER`, `CATALOG_DB_PASS` | catalog-db, catalog-service | PostgreSQL database, user and password |
| `USER_DB_NAME`, `USER_DB_USER`, `USER_DB_PASS` | user-db, user-service | MongoDB database and the account of this MongoDB instance |
| `ORDER_DB_NAME`, `ORDER_DB_USER`, `ORDER_DB_PASS` | order-db, order-service | MySQL database, user and password |
| `ORDER_DB_ROOT_PASS` | order-db | MySQL root password |
| `CATALOG_PORT`, `USER_PORT`, `ORDER_PORT` | – | Host ports for the APIs (default 5001, 5002, 8080) |

Inside its container every service reads the same four variables, mapped by Compose from the values above:

| Variable  | catalog-service | user-service | order-service |
|-----------|-----------------|--------------|---------------|
| `DB_HOST` | `catalog-db`    | `user-db`    | `order-db`    |
| `DB_NAME` | `$CATALOG_DB_NAME` | `$USER_DB_NAME` | `$ORDER_DB_NAME` |
| `DB_USER` | `$CATALOG_DB_USER` | `$USER_DB_USER` | `$ORDER_DB_USER` |
| `DB_PASS` | `$CATALOG_DB_PASS` | `$USER_DB_PASS` | `$ORDER_DB_PASS` |

The order service also gets `USER_SERVICE_URL` and `CATALOG_SERVICE_URL`.

### 2. Run

```bash
docker compose up -d --build --wait
```

`--wait` returns once every container reports healthy. Each service waits for its database's health check before
starting, and the order service also waits for the catalog and user services.

```bash
docker compose ps
```

All six containers running, as shown in Docker Desktop:

![Containers running in Docker Desktop](docs/screenshots/docker-desktop-containers.jpg)

```bash
docker compose logs -f order-service
```

Stop the stack and keep the data:

```bash
docker compose down
```

Stop the stack and delete all data. The schema scripts run only when a volume is empty, so use this after changing
them or the database credentials:

```bash
docker compose down -v
```

## API

All endpoints accept and return JSON. Every service also exposes `GET /health`, which checks the database
connection and returns `200 {"status":"ok"}` or `503`.

Errors share one shape:

```json
{ "error": "Validation failed", "details": { "isbn": "must be a valid ISBN-10 or ISBN-13" } }
```

| Status | Meaning |
|--------|---------|
| 400 | Body is not valid JSON or not a JSON object; bad query parameter |
| 404 | Record or route not found |
| 405 | Method not supported on that path |
| 409 | Unique constraint violated (book ISBN, user email) |
| 422 | Field validation failed; `details` lists each invalid field |
| 503 | Database or a dependent service is unreachable |

`PUT` replaces the whole record, so it takes the same fields as `POST`.

### Catalog service – `http://localhost:5001`

| Method | Path | Description |
|--------|------|-------------|
| GET    | `/catalog`      | List all books |
| GET    | `/catalog/{id}` | Get one book |
| POST   | `/catalog`      | Create a book; returns `201` and a `Location` header |
| PUT    | `/catalog/{id}` | Replace a book |
| DELETE | `/catalog/{id}` | Delete a book; returns `204` |

Book fields: `title`, `author`, `isbn` (required; ISBN-10 or ISBN-13, hyphens allowed, stored without them, unique),
`published_year`, `genre` (optional), `available_copies` (non-negative integer, default 0).

### User service – `http://localhost:5002`

| Method | Path | Description |
|--------|------|-------------|
| GET    | `/users`      | List all users |
| GET    | `/users/{id}` | Get one user (`id` is the MongoDB ObjectId) |
| POST   | `/users`      | Create a user; returns `201` and a `Location` header |
| PUT    | `/users/{id}` | Replace a user's profile |
| DELETE | `/users/{id}` | Delete a user; returns `204` |

User fields: `name`, `email` (required; stored lower-case, unique), `phone`, `address` (optional).

### Order service – `http://localhost:8080`

| Method | Path | Description |
|--------|------|-------------|
| GET    | `/orders`      | List orders; filter with `?user_id=` and/or `?book_id=` |
| GET    | `/orders/{id}` | Get one order |
| POST   | `/orders`      | Place an order; returns `201` and a `Location` header |
| PUT    | `/orders/{id}` | Replace an order |
| DELETE | `/orders/{id}` | Delete an order; returns `204` |

Order fields: `user_id` (user service id), `book_id` (catalog service id), `quantity` (1–10, default 1),
`status` (`pending`, `confirmed`, `completed`, `cancelled`; defaults to `pending` on create, required on update).

On `POST` and `PUT` the order service calls `GET /users/{user_id}` and `GET /catalog/{book_id}`. If either does not
exist the request fails with `422`; if either service is down it fails with `503`.

## Testing

The databases start empty. Create a book and a user first, then place an order with their ids.

### Postman

The `Wsa-Assignment2` Postman collection has a folder per service with list, get, create, update and delete
requests. The create requests store the new record's id in a collection variable, so running a folder top to
bottom creates, reads, updates and deletes a record.

## Testing evidence

The requests below were sent from Postman against the running stack.

### Catalog service

List all books (`GET /catalog`):

![List books](docs/screenshots/catalog-1-list-books.jpg)

Get one book (`GET /catalog/1`):

![Get book](docs/screenshots/catalog-2-get-book.jpg)

Create a book (`POST /catalog`). The ISBN is sent with a hyphen and stored without it:

![Create book](docs/screenshots/catalog-3-create-book.jpg)

Update the book (`PUT /catalog/6`):

![Update book](docs/screenshots/catalog-4-update-book.jpg)

Delete the book (`DELETE /catalog/6`):

![Delete book](docs/screenshots/catalog-5-delete-book.jpg)

Reading the deleted book returns `404`:

![Get deleted book](docs/screenshots/catalog-6-get-deleted-book.jpg)

### User service

List all users (`GET /users`):

![List users](docs/screenshots/user-1-list-users.jpg)

Get one user (`GET /users/{id}`):

![Get user](docs/screenshots/user-2-get-user.jpg)

Create a user (`POST /users`):

![Create user](docs/screenshots/user-3-create-user.jpg)

Update the user (`PUT /users/{id}`):

![Update user](docs/screenshots/user-4-update-user.jpg)

Delete the user (`DELETE /users/{id}`):

![Delete user](docs/screenshots/user-5-delete-user.jpg)

Reading the deleted user returns `404`:

![Get deleted user](docs/screenshots/user-6-get-deleted-user.jpg)

### Order service

List all orders (`GET /orders`):

![List orders](docs/screenshots/order-1-list-orders.jpg)

List the orders of one user (`GET /orders?user_id=...`):

![List orders of a user](docs/screenshots/order-2-list-orders-of-user.jpg)

Get one order (`GET /orders/1`):

![Get order](docs/screenshots/order-3-get-order.jpg)

Place an order (`POST /orders`). The order service checks with the user and catalog services that both exist:

![Create order](docs/screenshots/order-4-create-order.jpg)

An order for a user and a book that do not exist is rejected with `422`:

![Create order with unknown user and book](docs/screenshots/order-5-create-order-unknown-user-and-book.jpg)

Update the order (`PUT /orders/3`):

![Update order](docs/screenshots/order-6-update-order.jpg)

Delete the order (`DELETE /orders/3`):

![Delete order](docs/screenshots/order-7-delete-order.jpg)

Reading the deleted order returns `404`:

![Get deleted order](docs/screenshots/order-8-get-deleted-order.jpg)
