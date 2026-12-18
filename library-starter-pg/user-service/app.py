import os
import uuid

import psycopg2
import psycopg2.extras
from flask import Flask, jsonify, request

app = Flask(__name__)


def run(sql, params=None, fetch=None):
    conn = psycopg2.connect(
        host=os.getenv("DB_HOST", "user-db"),
        dbname=os.getenv("DB_NAME", "users_db"),
        user=os.getenv("DB_USER", "user_user"),
        password=os.getenv("DB_PASS", "user_pass"),
    )
    try:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute(sql, params)
            result = None
            if fetch == "all":
                result = cur.fetchall()
            elif fetch == "one":
                result = cur.fetchone()
            conn.commit()
            return result
    finally:
        conn.close()


@app.get("/health")
def health():
    return jsonify(status="ok")


@app.get("/users")
def list_users():
    return jsonify(run("SELECT * FROM users ORDER BY id", fetch="all"))


@app.get("/users/<user_id>")
def get_user(user_id):
    row = run("SELECT * FROM users WHERE id = %s", (user_id,), "one")
    if row is None:
        return jsonify(error="User not found"), 404
    return jsonify(row)


@app.post("/users")
def create_user():
    data = request.get_json(silent=True) or {}
    if not data.get("name") or not data.get("email"):
        return jsonify(error="name and email are required"), 400
    row = run(
        "INSERT INTO users (id, name, email) VALUES (%s, %s, %s) RETURNING *",
        (uuid.uuid4().hex[:8], data["name"], data["email"]), "one",
    )
    return jsonify(row), 201


@app.put("/users/<user_id>")
def update_user(user_id):
    data = request.get_json(silent=True) or {}
    if not data.get("name") and not data.get("email"):
        return jsonify(error="nothing to update"), 400
    row = run(
        "UPDATE users SET name = COALESCE(%s, name), email = COALESCE(%s, email) "
        "WHERE id = %s RETURNING *",
        (data.get("name"), data.get("email"), user_id), "one",
    )
    if row is None:
        return jsonify(error="User not found"), 404
    return jsonify(row)


@app.delete("/users/<user_id>")
def delete_user(user_id):
    row = run("DELETE FROM users WHERE id = %s RETURNING id", (user_id,), "one")
    if row is None:
        return jsonify(error="User not found"), 404
    return "", 204


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
