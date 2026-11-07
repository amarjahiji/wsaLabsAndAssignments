# Lab 1.1 — Simple RESTful API (Users CRUD)

A basic RESTful web service built with **Python + Flask** that supports CRUD
operations on a `Users` resource. Data is exchanged as JSON and stored
**in memory**: a Python list of dictionaries, each with `id`, `name` and
`email`. The data resets whenever the server restarts.

## Setup & run

```bash
cd Lab1.1
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python app.py
```

The server runs at **http://localhost:5001**. It uses 5001 instead of 5000
because macOS's AirPlay Receiver often occupies port 5000.

## Routes

| Method | Route              | Description                         | Success |
|--------|--------------------|-------------------------------------|---------|
| POST   | `/users`           | Create a user (`id`, `name`, `email` in body) | 201 |
| GET    | `/users`           | List all users                      | 200     |
| GET    | `/users/<user_id>` | Get one user by ID                  | 200     |
| PUT    | `/users/<user_id>` | Update `name` and/or `email`        | 200     |
| DELETE | `/users/<user_id>` | Delete a user by ID                 | 200     |

### Validation & errors

All errors return JSON in the form `{"error": "..."}`.

| Situation                                   | Status |
|---------------------------------------------|--------|
| Body is not a JSON object / field missing   | 400    |
| `id` not an integer, empty `name`, bad `email` | 400 |
| PUT body has neither `name` nor `email`     | 400    |
| A user with that `id` already exists (POST) | 409    |
| No user with that `id` (GET/PUT/DELETE)     | 404    |

## Example requests

```bash
# Create
curl -X POST http://localhost:5001/users \
  -H "Content-Type: application/json" \
  -d '{"id": 1, "name": "Amar", "email": "amar@example.com"}'

# List all
curl http://localhost:5001/users

# Get one
curl http://localhost:5001/users/1

# Update
curl -X PUT http://localhost:5001/users/1 \
  -H "Content-Type: application/json" \
  -d '{"email": "amar.j@example.com"}'

# Delete
curl -X DELETE http://localhost:5001/users/1
```

Example response for `POST /users`:

```json
{ "id": 1, "name": "Amar", "email": "amar@example.com" }
```
