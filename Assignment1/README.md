# Assignment 1: Clothing Web Store with Web Services

A web store that sells clothing. Every action goes through a RESTful API.

- **Backend:** Spring Boot 4.1 (Java 25), Spring Data JPA, Spring Security with JWT, MySQL, Swagger/OpenAPI.
- **Frontend:** Angular 22. A deliberately minimal UI that uses the product, order, user and report APIs.

```
Assignment1/
├── backend/            Spring Boot REST API (+ integration tests)
├── frontend/           Angular client
├── database/schema.sql MySQL DDL exported from the running database
├── docker-compose.yml  MySQL server for local development
└── README.md           This document (setup + API documentation)
```

---

## 1. Quick start

### Prerequisites

| Tool | Version used |
|---|---|
| Java (JDK) | 25 |
| Node.js / npm | 26 / 11 |
| Docker Desktop | any recent version (for MySQL) |

Maven does not need to be installed. The project ships with the Maven wrapper (`./mvnw`).

### 1.1 Start MySQL

```bash
docker compose up -d
```

This starts MySQL in the `webstore-mysql` container on **port 3307**. It uses 3307 so it doesn't clash with a local MySQL on 3306. The container creates the database `webstore` and the user `webstore` / `webstore`. Wait until `docker compose ps` shows `healthy`.

### 1.2 Start the backend

```bash
cd backend
./mvnw spring-boot:run
```

- The API runs at **http://localhost:8080**.
- Hibernate creates the tables on first start. If the database is empty, `DataSeeder` loads demo data: roles, users, clients, 18 products, discounts and 18 orders spread over the last 7 months, so the reports have data.
- Swagger UI: **http://localhost:8080/swagger-ui.html**
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Configuration can be overridden with environment variables:

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3307/webstore?serverTimezone=UTC&allowPublicKeyRetrieval=true&useSSL=false` |
| `DB_USERNAME` / `DB_PASSWORD` | `webstore` / `webstore` |
| `JWT_SECRET` | a development key (at least 32 bytes) |
| `CORS_ORIGINS` | `http://localhost:4200` |
| `SEED_DATA` | `true` |
| `PORT` | `8080` |

### 1.3 Start the frontend

```bash
cd frontend
npm install
npm start
```

Open **http://localhost:4200**. The dev server forwards `/api/*` to the backend through `proxy.conf.json`.

### 1.4 Run the tests

```bash
cd backend
./mvnw test
```

There are 39 integration tests. They start the full application against an in-memory H2 database in MySQL mode, so they don't need Docker. They cover:

- authentication
- advanced search
- real-time quantity
- the order flow and stock reservation
- role-based access control
- reports

### 1.5 Reset the database

```bash
docker compose down -v && docker compose up -d
```

Restarting the backend after this seeds the demo data again.

### Demo accounts

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `advanced` | `advanced123` | ADVANCED_USER |
| `simple` | `simple123` | SIMPLE_USER |
| `john` | `john123` | CUSTOMER (client John Doe) |
| `emma` | `emma123` | CUSTOMER (client Emma Smith) |

New customers can register from the UI or with `POST /api/auth/register`.

---

## 2. Roles and permissions

There are three staff levels, as the assignment requires, plus a **CUSTOMER** role for clients who shop and place orders.

| Capability | ADMIN | ADVANCED_USER | SIMPLE_USER | CUSTOMER | Public |
|---|:-:|:-:|:-:|:-:|:-:|
| Browse / search products, lookups, real-time quantity | ✔ | ✔ | ✔ | ✔ | ✔ |
| Create / edit products, adjust stock | ✔ | ✔ | ✔ | | |
| Create / edit categories, brands, sizes, colors, genders | ✔ | ✔ | ✔ | | |
| Delete products and lookups | ✔ | ✔ | | | |
| Apply / edit / delete discounts | ✔ | | | | |
| View all orders, update order status | ✔ | ✔ | | | |
| View clients | ✔ | ✔ | | | |
| Generate reports | ✔ | ✔ | | | |
| Manage users and roles | ✔ | | | | |
| Place orders, view and cancel own orders, edit own profile | | | | ✔ | |

Authorization is enforced in two layers:

- URL rules in `SecurityConfig` make the catalogue publicly readable.
- `@PreAuthorize` on every protected controller method checks the role.

---

## 3. Database design

The database is MySQL. `database/schema.sql` holds the exact DDL exported from the running database. There are 13 tables:

```mermaid
erDiagram
    roles ||--o{ users : "has"
    users ||--o| clients : "customer profile"
    clients ||--o{ orders : "places"
    orders ||--|{ order_items : "contains"
    products ||--o{ order_items : "ordered as"
    products ||--o{ discounts : "has"
    genders ||--o{ products : ""
    categories ||--o{ products : ""
    brands ||--o{ products : ""
    sizes ||--o{ products : ""
    colors ||--o{ products : ""

    products {
        bigint id PK
        varchar sku UK
        varchar name
        varchar description
        decimal price
        int initial_quantity
        bigint gender_id FK
        bigint category_id FK
        bigint brand_id FK
        bigint size_id FK
        bigint color_id FK
        bit active
    }
    orders {
        bigint id PK
        bigint client_id FK
        varchar status
        decimal total_amount
        varchar shipping_address
        datetime created_at
    }
    order_items {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        int quantity
        decimal unit_price
        decimal discount_percentage
        decimal line_total
    }
    discounts {
        bigint id PK
        bigint product_id FK
        decimal percentage
        date start_date
        date end_date
        bit active
    }
    reports {
        bigint id PK
        varchar type
        varchar parameters
        varchar generated_by
        datetime generated_at
        mediumtext data
    }
```

| Table | Purpose |
|---|---|
| `products` | The main resource. Each row is one sellable item: name, description, base `price`, `initial_quantity` (stock), and foreign keys to gender, category, brand, size and color. `sku` is unique. `active=false` hides a product that was already ordered and therefore can't be deleted. |
| `categories`, `brands`, `sizes`, `colors`, `genders` | Lookup tables. Each has a unique `name` and a unique `slug` (`Tommy Hilfiger` → `tommy_hilfiger`) that search uses. Categories and brands have a description, colors a `hex_code`, sizes a `sort_order`. |
| `roles` | `ADMIN`, `ADVANCED_USER`, `SIMPLE_USER`, `CUSTOMER`. |
| `users` | Login accounts: unique username and email, BCrypt password hash, role, enabled flag. |
| `clients` | Customer information (name, contact details, address), linked one-to-one to a CUSTOMER user. |
| `orders` | One order per checkout: client, status (`PENDING → CONFIRMED → SHIPPED → DELIVERED`, or `CANCELLED`), total, shipping address, timestamps. |
| `order_items` | The products in an order. The quantity, the unit price **after** discount and the discount percentage are stored, so historical orders keep their prices when prices change later. |
| `discounts` | Discount management: a percentage per product with a start date, an optional end date and an active flag. A product's effective price uses the highest discount active today. |
| `reports` | Every generated earnings or top-products report is stored here, with its parameters, author and JSON result, so reports can be reviewed later. |

### Stock calculation

There is no `stock` column that the code updates by hand. Stock is calculated from the order tables every time it's read:

```
sold      = Σ order_items.quantity where order.status ∈ {CONFIRMED, SHIPPED, DELIVERED}
reserved  = Σ order_items.quantity where order.status = PENDING
current   = initial_quantity − sold
available = current − reserved
```

- Placing an order checks `available` and reserves the units.
- Cancelling an order releases them automatically, because cancelled orders are not counted.
- Products in an order are locked with `SELECT … FOR UPDATE` while it's placed, so two simultaneous orders can't oversell.
- Restocking uses `PATCH /api/products/{id}/stock`, which increases `initial_quantity`.

---

## 4. API documentation

- **Base URL:** `http://localhost:8080`
- **Format:** all requests and responses are JSON.
- **Interactive docs:** Swagger UI at `/swagger-ui.html`. Click *Authorize* and paste a token there.

### 4.1 Authentication

Call `POST /api/auth/login` to get a JWT, then send it on every protected request:

```
Authorization: Bearer <token>
```

The token is signed with HS256 and expires after 60 minutes. Its claims are `sub` (username), `uid` (user id) and `roles`.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/login` | public | Log in and return `{ token, tokenType, expiresIn, user }` |
| POST | `/api/auth/register` | public | Create a CUSTOMER account and client profile, and return a token |
| GET | `/api/auth/me` | authenticated | The current user |

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": { "id": 1, "username": "admin", "email": "admin@webstore.com", "role": "ADMIN", "enabled": true, "createdAt": "2026-11-08T16:16:49" }
}
```

### 4.2 Products

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/products` | public | Paged list. Accepts every search filter below |
| GET | `/api/products/search` | public | **Advanced search** (same handler) |
| GET | `/api/products/{id}` | public | One product, with effective price and live stock |
| GET | `/api/products/{id}/quantity` | public | **Real-time quantity** |
| POST | `/api/products` | staff | Create a product |
| PUT | `/api/products/{id}` | staff | Update a product |
| PATCH | `/api/products/{id}/stock` | staff | Add stock (`{"adjustment": 20}`) or remove it (`{"adjustment": -5}`) |
| DELETE | `/api/products/{id}` | ADMIN, ADVANCED_USER | Delete the product, or deactivate it if it has already been ordered |

Request body for POST and PUT:

```json
{
  "sku": "NIKE-HD-M-BLK-L",
  "name": "Nike Club Hoodie",
  "description": "Brushed fleece hoodie",
  "price": 64.99,
  "initialQuantity": 50,
  "genderId": 1, "categoryId": 6, "brandId": 1, "sizeId": 4, "colorId": 1,
  "imageUrl": null,
  "active": true
}
```

Product response:

```json
{
  "id": 8, "sku": "TH-JKT-M-NVY-XL", "name": "Tommy Hilfiger Padded Puffer Jacket",
  "price": 189.00, "discountPercentage": 25.00, "finalPrice": 141.75,
  "gender": {"id": 1, "name": "Men", "slug": "men"},
  "category": {"id": 4, "name": "Jackets", "slug": "jackets"},
  "brand": {"id": 4, "name": "Tommy Hilfiger", "slug": "tommy_hilfiger"},
  "size": {"id": 5, "name": "XL", "slug": "xl"},
  "color": {"id": 5, "name": "Navy", "slug": "navy"},
  "initialQuantity": 15, "soldQuantity": 1, "currentQuantity": 14, "availableQuantity": 14,
  "inStock": true, "active": true
}
```

### 4.3 Advanced product search

`GET /api/products/search` combines any of these filters:

| Parameter | Example | Notes |
|---|---|---|
| `gender` | `women` | Name or id, case-insensitive |
| `category` | `jackets` | |
| `brand` | `tommy_hilfiger` | Spaces can be written as underscores |
| `size` | `M` or `M,L` | Comma-separated values mean "any of" |
| `color` | `red` | |
| `price_min`, `price_max` | `20`, `100` | Compared with the list price |
| `availability` | `in_stock` / `out_of_stock` | Calculated from the order tables (`in_stock=true` also works) |
| `q` | `jeans` | Free text in name, description or SKU |
| `sort_by` | `price` | `id` (default), `name`, `price`, `created_at` |
| `direction` | `desc` | `asc` (default) or `desc` |
| `page`, `page_size` | `0`, `12` | Pagination: `page` starts at 0, `page_size` is 1–100 |

The assignment's examples:

```bash
curl "http://localhost:8080/api/products/search?gender=men&category=jackets&price_min=50&price_max=200"
curl "http://localhost:8080/api/products/search?gender=women&brand=tommy_hilfiger&size=M&color=red&price_min=20&price_max=100"
curl "http://localhost:8080/api/products/search?availability=out_of_stock"
```

The response is a page:

```json
{ "content": [ { "...product..." } ], "page": 0, "pageSize": 12, "totalElements": 1, "totalPages": 1 }
```

### 4.4 Real-time product quantity

`GET /api/products/{id}/quantity`

```json
{
  "product_id": 1,
  "name": "Nike Dri-FIT Training T-Shirt",
  "initial_quantity": 120,
  "sold_quantity": 8,
  "current_quantity": 112,
  "reserved_quantity": 0,
  "available_quantity": 112,
  "in_stock": true
}
```

`current_quantity = initial_quantity − sold_quantity`. Sold units are the units in CONFIRMED, SHIPPED and DELIVERED orders. `reserved_quantity` counts units in PENDING orders, which can't be sold to someone else.

### 4.5 Lookups: categories, brands, sizes, colors, genders

These five resources share the same endpoints. `{resource}` is `categories`, `brands`, `sizes`, `colors` or `genders`.

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/{resource}` | public |
| GET | `/api/{resource}/{id}` | public |
| POST | `/api/{resource}` | staff |
| PUT | `/api/{resource}/{id}` | staff |
| DELETE | `/api/{resource}/{id}` | ADMIN, ADVANCED_USER (returns 409 if a product still uses it) |

Body: `{"name": "Hats", "description": "Caps and beanies"}`. Colors also take `"hexCode": "#FF0000"` and sizes take `"sortOrder": 7`.

### 4.6 Discounts

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/products/{id}/discounts` | public | Discount history of a product |
| POST | `/api/products/{id}/discounts` | ADMIN | Apply a discount |
| GET | `/api/discounts?current=true` | staff | All discounts, or only those active today |
| GET | `/api/discounts/{id}` | staff | One discount |
| PUT | `/api/discounts/{id}` | ADMIN | Change a discount |
| DELETE | `/api/discounts/{id}` | ADMIN | Remove a discount |

```json
{ "percentage": 20, "description": "Black Friday", "startDate": "2026-11-27", "endDate": "2026-11-30", "active": true }
```

`startDate` defaults to today. An `endDate` of `null` means the discount has no end.

### 4.7 Orders

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/orders` | CUSTOMER | Place an order: checks stock, applies current discounts, creates a PENDING order |
| GET | `/api/orders/my` | CUSTOMER | The customer's own orders |
| POST | `/api/orders/{id}/cancel` | CUSTOMER | Cancel one of your own PENDING orders |
| GET | `/api/orders/{id}` | owner, ADMIN, ADVANCED_USER | One order with its items |
| GET | `/api/orders?status=PENDING&client_id=1&from=2026-11-01&to=2026-11-30&page=0&page_size=20` | ADMIN, ADVANCED_USER | All orders, filtered and paged |
| PATCH | `/api/orders/{id}/status` | ADMIN, ADVANCED_USER | Change the status, e.g. `{"status": "CONFIRMED"}` |

Place an order:

```json
{ "items": [ { "productId": 8, "quantity": 1 }, { "productId": 3, "quantity": 2 } ], "shippingAddress": "optional, defaults to the client address" }
```

Allowed status changes:

```
PENDING   → CONFIRMED | CANCELLED
CONFIRMED → SHIPPED   | CANCELLED
SHIPPED   → DELIVERED
```

Any other change returns `400`. Ordering more than is available returns `409`.

### 4.8 Clients

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/clients/me` | CUSTOMER |
| PUT | `/api/clients/me` | CUSTOMER |
| GET | `/api/clients?q=smith` | ADMIN, ADVANCED_USER |
| GET | `/api/clients/{id}` | ADMIN, ADVANCED_USER |
| GET | `/api/clients/{id}/orders` | ADMIN, ADVANCED_USER |
| PUT | `/api/clients/{id}` | ADMIN |

### 4.9 Users and roles (ADMIN only)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users?role=SIMPLE_USER` | List users, optionally by role |
| GET | `/api/users/{id}` | One user |
| POST | `/api/users` | Create a user: `{"username","email","password","role"}` |
| PUT | `/api/users/{id}` | Change `email`, `password`, `role` or `enabled` (all optional) |
| DELETE | `/api/users/{id}` | Delete a user (returns 409 if the user has orders; disable the account instead) |
| GET | `/api/roles` | List the roles |

Admins can't demote, disable or delete their own account. Customer and staff accounts can't be converted into each other.

### 4.10 Reports (ADMIN, ADVANCED_USER)

Revenue counts only CONFIRMED, SHIPPED and DELIVERED orders.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/reports/earnings?period=daily&from=2026-10-01&to=2026-10-31` | Earnings per day. Default range: the last 30 days |
| GET | `/api/reports/earnings?period=monthly` | Earnings per month. Default range: the last 12 months |
| GET | `/api/reports/top-products?limit=10&from=&to=` | Top-selling products by units sold, with revenue. Default range: the last 30 days |
| GET | `/api/reports/summary` | Total revenue, orders by status, active products, clients, low-stock products |
| GET | `/api/reports/history` | Reports generated before (from the `reports` table) |
| GET | `/api/reports/history/{id}` | One stored report, including its JSON data |

Earnings response:

```json
{
  "period": "monthly", "from": "2025-12-01", "to": "2026-11-08",
  "totalOrders": 15, "totalItemsSold": 50, "totalRevenue": 2053.52, "averageOrderValue": 136.90,
  "entries": [ { "period": "2026-10", "orders": 6, "itemsSold": 21, "revenue": 840.81 } ]
}
```

Top-products response:

```json
{
  "from": "2026-10-10", "to": "2026-11-08", "limit": 3,
  "products": [ { "productId": 17, "name": "Adidas Kids 3-Stripes T-Shirt", "sku": "ADI-TS-C-BLU-S", "unitsSold": 6, "revenue": 107.94 } ]
}
```

### 4.11 Errors

Every error has the same shape:

```json
{
  "timestamp": "2026-11-08T15:20:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/products",
  "fieldErrors": { "price": "must not be null" }
}
```

| Status | Meaning |
|---|---|
| 400 | Validation error, bad parameter or invalid status change |
| 401 | Missing, invalid or expired token, or wrong credentials |
| 403 | The role isn't allowed to do this |
| 404 | The resource doesn't exist, or belongs to another customer |
| 409 | Duplicate (SKU, username, name), not enough stock, or the record is still in use |

---

## 5. Frontend

The Angular app in `frontend/` is kept minimal on purpose. It uses every API group:

- **Shop** (`/`): filter panel wired to the advanced search API, with sorting and pagination.
- **Product page** (`/products/:id`): details, discount history and the real-time stock table from `/quantity`.
- **Cart and checkout** (`/cart`): the cart is stored in localStorage. Checkout calls `POST /api/orders` and needs a customer login.
- **My orders** (`/orders`): the customer's orders, with cancel for pending ones.
- **Admin area** (`/admin`): which tabs appear depends on the role.
  - *Products:* create, edit, stock adjustment, discounts (ADMIN), delete.
  - *Catalog:* lookup tables.
  - *Orders:* status workflow.
  - *Reports:* summary, daily/monthly earnings, top sellers.
  - *Users:* create, change role, enable/disable, delete.

An HTTP interceptor attaches the JWT to requests and logs the user out when the API returns 401. Route guards hide pages the role can't use.

---

## 6. Backend structure

```
backend/src/main/java/com/webstore/
├── config/      SecurityConfig (JWT, CORS, rules), OpenApiConfig, DataSeeder
├── domain/      JPA entities: Product, Order, OrderItem, Discount, Client, User, Role, Report, lookups
├── dto/         Request/response records with Bean Validation
├── exception/   ApiException + GlobalExceptionHandler (uniform JSON errors)
├── repository/  Spring Data repositories (JPQL aggregates, row locking)
├── security/    JwtService, CurrentUser, JSON 401/403 handlers, role expressions
├── service/     Business logic: products, search specifications, stock, discounts, orders, reports, users
├── util/        Slug and price helpers
└── web/         REST controllers
```

Tests are in `backend/src/test/java/com/webstore/`: `AuthApiTest`, `ProductSearchApiTest`, `OrderFlowApiTest`, `RoleAccessApiTest` and `ReportApiTest`.
