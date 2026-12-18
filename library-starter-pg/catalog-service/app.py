import os

import psycopg2
import psycopg2.extras
from flask import Flask, jsonify, request

app = Flask(__name__)


def run(sql, params=None, fetch=None):
    conn = psycopg2.connect(
        host=os.getenv("DB_HOST", "catalog-db"),
        dbname=os.getenv("DB_NAME", "catalog_db"),
        user=os.getenv("DB_USER", "catalog_user"),
        password=os.getenv("DB_PASS", "catalog_pass"),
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


@app.get("/catalog")
def list_books():
    q = request.args.get("q")
    if q:
        like = f"%{q}%"
        rows = run(
            "SELECT * FROM books WHERE title ILIKE %s OR author ILIKE %s ORDER BY id",
            (like, like), "all",
        )
    else:
        rows = run("SELECT * FROM books ORDER BY id", fetch="all")
    return jsonify(rows)


@app.get("/catalog/<int:book_id>")
def get_book(book_id):
    row = run("SELECT * FROM books WHERE id = %s", (book_id,), "one")
    if row is None:
        return jsonify(error="Book not found"), 404
    return jsonify(row)


@app.post("/catalog")
def create_book():
    data = request.get_json(silent=True) or {}
    if not data.get("title") or not data.get("author"):
        return jsonify(error="title and author are required"), 400
    row = run(
        "INSERT INTO books (title, author, year) VALUES (%s, %s, %s) RETURNING *",
        (data["title"], data["author"], data.get("year")), "one",
    )
    return jsonify(row), 201


@app.put("/catalog/<int:book_id>")
def update_book(book_id):
    data = request.get_json(silent=True) or {}
    row = run(
        "UPDATE books SET title = COALESCE(%s, title), author = COALESCE(%s, author), "
        "year = COALESCE(%s, year) WHERE id = %s RETURNING *",
        (data.get("title"), data.get("author"), data.get("year"), book_id), "one",
    )
    if row is None:
        return jsonify(error="Book not found"), 404
    return jsonify(row)


@app.delete("/catalog/<int:book_id>")
def delete_book(book_id):
    row = run("DELETE FROM books WHERE id = %s RETURNING id", (book_id,), "one")
    if row is None:
        return jsonify(error="Book not found"), 404
    return "", 204


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
