# Online Library: starter stack

Three microservices, each with its own database, on the `library-net` network.

| Service | Tech | Database | Host port | Container port |
|---|---|---|---|---|
| catalog-service | Python / Flask | PostgreSQL | 5001 | 5000 |
| user-service | Python / Flask | PostgreSQL (separate instance) | 5002 | 5000 |
| order-service | PHP | MySQL | 5003 | 80 |

## Run

    docker compose up -d --build
    docker compose ps

## Try it

    curl http://localhost:5001/catalog
    curl "http://localhost:5001/catalog?q=python"
    curl http://localhost:5001/catalog/1
    curl http://localhost:5002/users
    curl http://localhost:5002/users/u1
    curl http://localhost:5003/orders
    curl "http://localhost:5003/orders?user_id=u1"
    curl -X POST http://localhost:5003/orders \
         -H "Content-Type: application/json" \
         -d '{"user_id":"u1","book_id":2,"quantity":1}'

## Reset (deletes all data)

    docker compose down -v

## Endpoints

- Catalog: GET/POST `/catalog`, GET/PUT/DELETE `/catalog/<id>`, `?q=` searches title and author
- Users: GET/POST `/users`, GET/PUT/DELETE `/users/<id>`
- Orders: GET/POST `/orders`, GET/PUT/DELETE `/orders/<id>`, `?user_id=` filters
- Each service also has `/health`
