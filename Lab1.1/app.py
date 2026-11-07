"""Lab 1.1 - A simple RESTful API for a "Users" resource.

Data is kept in memory: `users` is a plain list of dictionaries, each with
an `id`, `name` and `email`. Everything is lost when the server restarts.
"""

from flask import Flask, jsonify, request

app = Flask(__name__)

# In-memory storage (no database yet).
users = []


def find_user(user_id):
    """Return the user dict with the given id, or None."""
    return next((u for u in users if u["id"] == user_id), None)


def error(message, status):
    return jsonify({"error": message}), status


def is_valid_email(email):
    return isinstance(email, str) and "@" in email and "." in email.split("@")[-1]


@app.post("/users")
def create_user():
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return error("Request body must be a JSON object", 400)

    missing = [f for f in ("id", "name", "email") if f not in data]
    if missing:
        return error(f"Missing required field(s): {', '.join(missing)}", 400)

    user_id, name, email = data["id"], data["name"], data["email"]

    if not isinstance(user_id, int) or isinstance(user_id, bool):
        return error("'id' must be an integer", 400)
    if not isinstance(name, str) or not name.strip():
        return error("'name' must be a non-empty string", 400)
    if not is_valid_email(email):
        return error("'email' must be a valid email address", 400)
    if find_user(user_id):
        return error(f"User with id {user_id} already exists", 409)

    user = {"id": user_id, "name": name.strip(), "email": email.strip()}
    users.append(user)
    return jsonify(user), 201


@app.get("/users")
def get_users():
    return jsonify(users), 200


@app.get("/users/<int:user_id>")
def get_user(user_id):
    user = find_user(user_id)
    if not user:
        return error(f"User with id {user_id} not found", 404)
    return jsonify(user), 200


@app.put("/users/<int:user_id>")
def update_user(user_id):
    user = find_user(user_id)
    if not user:
        return error(f"User with id {user_id} not found", 404)

    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return error("Request body must be a JSON object", 400)
    if "name" not in data and "email" not in data:
        return error("Provide at least one of 'name' or 'email' to update", 400)

    if "name" in data:
        if not isinstance(data["name"], str) or not data["name"].strip():
            return error("'name' must be a non-empty string", 400)
    if "email" in data:
        if not is_valid_email(data["email"]):
            return error("'email' must be a valid email address", 400)

    # Validate everything first, then apply, so a bad field never leaves a
    # half-updated user behind.
    if "name" in data:
        user["name"] = data["name"].strip()
    if "email" in data:
        user["email"] = data["email"].strip()

    return jsonify(user), 200


@app.delete("/users/<int:user_id>")
def delete_user(user_id):
    user = find_user(user_id)
    if not user:
        return error(f"User with id {user_id} not found", 404)
    users.remove(user)
    return jsonify({"message": f"User {user_id} deleted", "user": user}), 200


@app.errorhandler(404)
def not_found(_):
    return error("Resource not found", 404)


@app.errorhandler(405)
def method_not_allowed(_):
    return error("Method not allowed", 405)


if __name__ == "__main__":
    # Port 5001 because macOS's AirPlay Receiver often occupies 5000.
    app.run(debug=True, port=5001)
