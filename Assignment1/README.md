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
- Hibernate creates the tables on first start. If the database is empty, `DataSeeder` loads demo data: roles, users, clients, 18 products (four of them in several sizes and colors, 31 variants in all), discounts and 18 orders spread over the last 7 months, so the reports have data.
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
| `john` | `john123` | CUSTOMER (client John Doe) |
| `emma` | `emma123` | CUSTOMER (client Emma Smith) |

New customers can register from the UI or with `POST /api/auth/register`.

---

## 2. Roles and permissions

There are two roles: **ADMIN** runs the store, and **CUSTOMER** is a client who shops and places orders.

| Capability | ADMIN | CUSTOMER | Public |
|---|:-:|:-:|:-:|
| Browse / search products, lookups, real-time quantity | ✔ | ✔ | ✔ |
| Create / edit / delete products, adjust stock | ✔ | | |
| Create / edit / delete categories, brands, sizes, colors, genders | ✔ | | |
| Apply / edit / delete discounts | ✔ | | |
| View all orders, update order status | ✔ | | |
| View clients | ✔ | | |
| Generate reports | ✔ | | |
| Manage users | ✔ | | |
| Place orders, view and cancel own orders, edit own profile | | ✔ | |

A user's role is set when the account is created and can't be changed afterwards: a customer has a client profile and orders, an admin has neither.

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
    products ||--|{ product_variants : "sold as"
    products ||--o{ order_items : "ordered as"
    products ||--o{ discounts : "has"
    genders ||--o{ products : ""
    categories ||--o{ products : ""
    brands ||--o{ products : ""
    sizes ||--o{ product_variants : ""
    colors ||--o{ product_variants : ""
    sizes ||--o{ order_items : ""
    colors ||--o{ order_items : ""

    products {
        bigint id PK
        varchar sku UK
        varchar name
        varchar description
        decimal price
        bigint gender_id FK
        bigint category_id FK
        bigint brand_id FK
        bit active
    }
    product_variants {
        bigint id PK
        bigint product_id FK
        bigint size_id FK
        bigint color_id FK
        int initial_quantity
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
        bigint size_id FK
        bigint color_id FK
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
| `products` | The main resource: name, description, base `price`, and foreign keys to gender, category and brand. `sku` is unique. `active=false` hides a product that was already ordered and therefore can't be deleted. |
| `product_variants` | The sizes and colors a product is sold in. One row per product, size and color, each with its own `initial_quantity` (stock). The combination is unique. A product has at least one variant. |
| `categories`, `brands`, `sizes`, `colors`, `genders` | Lookup tables. Each has a unique `name` and a unique `slug` (`Tommy Hilfiger` → `tommy_hilfiger`) that search uses. Categories and brands have a description, colors a `hex_code`, sizes a `sort_order`. |
| `roles` | `ADMIN`, `CUSTOMER`. |
| `users` | Login accounts: unique username and email, BCrypt password hash, role, enabled flag. |
| `clients` | Customer information (name, contact details, address), linked one-to-one to a CUSTOMER user. |
| `orders` | One order per checkout: client, status (`PENDING → CONFIRMED → SHIPPED → DELIVERED`, or `CANCELLED`), total, shipping address, timestamps. |
| `order_items` | The products in an order, with the size and color bought. The quantity, the unit price **after** discount and the discount percentage are stored, so historical orders keep their prices when prices change later. |
| `discounts` | Discount management: a percentage per product with a start date, an optional end date and an active flag. A product's effective price uses the highest discount active today. |
| `reports` | Every generated earnings or top-products report is stored here, with its parameters, author and JSON result, so reports can be reviewed later. |

### Stock calculation

There is no `stock` column that the code updates by hand. Stock is calculated per variant (product, size and color) from the order tables every time it's read:

```
sold      = Σ order_items.quantity for this product, size and color where order.status ∈ {CONFIRMED, SHIPPED, DELIVERED}
reserved  = Σ order_items.quantity for this product, size and color where order.status = PENDING
current   = product_variants.initial_quantity − sold
available = current − reserved
```

A product's totals are the sums over its variants.

- Placing an order checks `available` for the size and color ordered, and reserves the units.
- Cancelling an order releases them automatically, because cancelled orders are not counted.
- Products in an order are locked with `SELECT … FOR UPDATE` while it's placed, so two simultaneous orders can't oversell.
- Restocking uses `PATCH /api/products/{id}/stock` with a size and color, which increases that variant's `initial_quantity`.
- A variant can't be removed, or set below, once units of it are sold or reserved.

A database created before variants existed is upgraded with `database/migrate-to-variants.sql` (stop the backend, run it once). Every existing product becomes one variant with its old size, color and quantity.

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
| POST | `/api/products` | ADMIN | Create a product |
| PUT | `/api/products/{id}` | ADMIN | Update a product |
| PATCH | `/api/products/{id}/stock` | ADMIN | Add stock to one size and color (`{"sizeId": 3, "colorId": 1, "adjustment": 20}`) or remove it (`"adjustment": -5`) |
| DELETE | `/api/products/{id}` | ADMIN | Delete the product, or deactivate it if it has already been ordered |

Request body for POST and PUT:

```json
{
  "sku": "NIKE-HD-M-BLK-L",
  "name": "Nike Club Hoodie",
  "description": "Brushed fleece hoodie",
  "price": 64.99,
  "genderId": 1, "categoryId": 6, "brandId": 1,
  "variants": [
    { "sizeId": 3, "colorId": 1, "initialQuantity": 30 },
    { "sizeId": 4, "colorId": 1, "initialQuantity": 20 },
    { "sizeId": 4, "colorId": 7, "initialQuantity": 15 }
  ],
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
  "sizes": [{"id": 5, "name": "XL", "slug": "xl"}],
  "colors": [{"id": 5, "name": "Navy", "slug": "navy"}],
  "variants": [
    { "id": 8, "size": {"id": 5, "name": "XL", "slug": "xl"}, "color": {"id": 5, "name": "Navy", "slug": "navy"},
      "initialQuantity": 15, "soldQuantity": 1, "currentQuantity": 14, "reservedQuantity": 0,
      "availableQuantity": 14, "inStock": true }
  ],
  "initialQuantity": 15, "soldQuantity": 1, "currentQuantity": 14, "availableQuantity": 14,
  "inStock": true, "active": true
}
```

The quantities at the end are totals over all variants. On update, variants are matched by size and color: new combinations are added, existing ones get the new quantity, missing ones are removed. Listing the same size and color twice is a 400. A variant with sold or reserved units can't be removed or set below those units (400).

### 4.3 Advanced product search

`GET /api/products/search` combines any of these filters:

| Parameter | Example | Notes |
|---|---|---|
| `gender` | `women` | Name or id, case-insensitive |
| `category` | `jackets` | |
| `brand` | `tommy_hilfiger` | Spaces can be written as underscores |
| `size` | `M` or `M,L` | Comma-separated values mean "any of". Matches products with at least one variant in that size |
| `color` | `red` | Matches products with at least one variant in that color |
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
  "initial_quantity": 410,
  "sold_quantity": 8,
  "current_quantity": 402,
  "reserved_quantity": 0,
  "available_quantity": 402,
  "in_stock": true,
  "variants": [
    { "size": "S", "color": "Black", "initial_quantity": 80, "sold_quantity": 0, "current_quantity": 80,
      "reserved_quantity": 0, "available_quantity": 80, "in_stock": true },
    { "size": "M", "color": "Black", "initial_quantity": 120, "sold_quantity": 8, "current_quantity": 112,
      "reserved_quantity": 0, "available_quantity": 112, "in_stock": true },
    "… M / White, L / Black, L / White"
  ]
}
```

The top-level fields are totals; `variants` has the same figures per size and color. `current_quantity = initial_quantity − sold_quantity`. Sold units are the units in CONFIRMED, SHIPPED and DELIVERED orders. `reserved_quantity` counts units in PENDING orders, which can't be sold to someone else.

### 4.5 Lookups: categories, brands, sizes, colors, genders

Each of these five resources has its own controller with the same endpoints. `{resource}` is `categories`, `brands`, `sizes`, `colors` or `genders`.

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/{resource}` | public |
| GET | `/api/{resource}/{id}` | public |
| POST | `/api/{resource}` | ADMIN |
| PUT | `/api/{resource}/{id}` | ADMIN |
| DELETE | `/api/{resource}/{id}` | ADMIN (returns 409 if a product still uses it) |

Body: `{"name": "Hats", "description": "Caps and beanies"}`. Colors also take `"hexCode": "#FF0000"` and sizes take `"sortOrder": 7`.

### 4.6 Discounts

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/products/{id}/discounts` | public | Discount history of a product |
| POST | `/api/products/{id}/discounts` | ADMIN | Apply a discount |
| GET | `/api/discounts?current=true` | ADMIN | All discounts, or only those active today |
| GET | `/api/discounts/{id}` | ADMIN | One discount |
| PUT | `/api/discounts/{id}` | ADMIN | Change a discount |
| DELETE | `/api/discounts/{id}` | ADMIN | Remove a discount |

```json
{ "percentage": 20, "description": "Black Friday", "startDate": "2026-11-27", "endDate": "2026-11-30", "active": true }
```

`startDate` defaults to today. An `endDate` of `null` means the discount has no end. A discount only counts between its start and end dates, and only while `active` is true. If several are active, the highest one wins.

The admin Products page uses these endpoints like this:

- **Apply** with a percentage and optional **From** / **To** dates. It first ends the product's active discounts, then posts the new one. If From is today or empty, the old ones are switched off with `PUT … "active": false`. If From is in the future, the old ones get an end date of the day before, so the current price holds until the new discount starts.
- **Remove** switches the active discounts off with `PUT … "active": false`.

Discounts are never deleted from the page, so the product page keeps the full discount history.

### 4.7 Orders

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/orders` | CUSTOMER | Place an order: checks stock, applies current discounts, creates a PENDING order |
| GET | `/api/orders/my` | CUSTOMER | The customer's own orders |
| POST | `/api/orders/{id}/cancel` | CUSTOMER | Cancel one of your own PENDING orders |
| GET | `/api/orders/{id}` | owner, ADMIN | One order with its items |
| GET | `/api/orders?status=PENDING&client_id=1&from=2026-11-01&to=2026-11-30&page=0&page_size=20` | ADMIN | All orders, filtered and paged |
| PATCH | `/api/orders/{id}/status` | ADMIN | Change the status, e.g. `{"status": "CONFIRMED"}` |

Place an order:

```json
{ "items": [ { "productId": 8, "sizeId": 5, "colorId": 5, "quantity": 1 },
             { "productId": 1, "sizeId": 3, "colorId": 1, "quantity": 2 } ],
  "shippingAddress": "optional, defaults to the client address" }
```

Each line names a size and color. A combination the product isn't sold in is a 400; more than its available stock is a 409. Order items in responses include `size` and `color`.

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
| GET | `/api/clients?q=smith` | ADMIN |
| GET | `/api/clients/{id}` | ADMIN |
| GET | `/api/clients/{id}/orders` | ADMIN |
| PUT | `/api/clients/{id}` | ADMIN |

### 4.9 Users and roles (ADMIN only)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users?role=CUSTOMER` | List users, optionally by role |
| GET | `/api/users/{id}` | One user |
| POST | `/api/users` | Create a user: `{"username","email","password","role"}` |
| PUT | `/api/users/{id}` | Change `email`, `password` or `enabled` (all optional; the role can't be changed) |
| DELETE | `/api/users/{id}` | Delete a user (returns 409 if the user has orders; disable the account instead) |
| GET | `/api/roles` | List the roles (`ADMIN`, `CUSTOMER`) |

Admins can't disable or delete their own account.

### 4.10 Reports (ADMIN only)

Revenue counts only CONFIRMED, SHIPPED and DELIVERED orders.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/reports/earnings?period=daily&from=2026-10-01&to=2026-10-31` | Earnings per day. Default range: the last 30 days |
| GET | `/api/reports/earnings?period=monthly` | Earnings per month. Default range: the last 12 months |
| GET | `/api/reports/top-products?limit=10&from=&to=` | Top-selling products by units sold, with revenue. Default range: the last 30 days |
| GET | `/api/reports/summary` | Total revenue, orders by status, active products, clients, low stock per size and color |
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

- **Shop** (`/`): filter panel wired to the advanced search API, with sorting and pagination. Cards list the sizes and colors; a product with one variant goes straight to the cart, others link to the product page to choose.
- **Product page** (`/products/:id`): customers see the price (with the offer end date), size and color buttons, a simple stock badge (In stock, Only 3 left, Out of stock) and Add to cart. Admins instead see the real-time stock table from `/quantity` (one row per size and color plus totals) and the discount history.
- **Cart and checkout** (`/cart`): the cart is stored in localStorage, one line per product, size and color. Checkout calls `POST /api/orders` and needs a customer login.
- **My orders** (`/orders`): the customer's orders, with cancel for pending ones.
- **Admin area** (`/admin`): ADMIN only.
  - *Products:* create and edit with a list of sizes and colors (each with its quantity), stock adjustment per size and color, delete, and discounts (apply now or for a date range, lower, remove).
  - *Catalog:* lookup tables.
  - *Orders:* status workflow.
  - *Reports:* summary, daily/monthly earnings, top sellers.
  - *Users:* create (as ADMIN or CUSTOMER), enable/disable, delete.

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

Tests are in `backend/src/test/java/com/webstore/`: `AuthApiTest`, `ProductSearchApiTest`, `OrderFlowApiTest`, `LookupApiTest`, `DiscountApiTest`, `ProductVariantApiTest`, `RoleAccessApiTest` and `ReportApiTest` (59 tests).
