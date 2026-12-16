import os
import re
from datetime import date

from flask import Flask, jsonify, request
from psycopg import errors
from psycopg.rows import dict_row
from psycopg_pool import ConnectionPool
from werkzeug.exceptions import BadRequest, HTTPException, NotFound

ISBN_PATTERN = re.compile(r"^(\d{9}[\dX]|\d{13})$")
BOOK_COLUMNS = "id, title, author, isbn, published_year, genre, available_copies, created_at, updated_at"

app = Flask(__name__)

pool = ConnectionPool(
    kwargs={
        "host": os.environ["DB_HOST"],
        "port": int(os.environ.get("DB_PORT", "5432")),
        "dbname": os.environ["DB_NAME"],
        "user": os.environ["DB_USER"],
        "password": os.environ["DB_PASS"],
        "row_factory": dict_row,
    },
    min_size=1,
    max_size=int(os.environ.get("DB_POOL_SIZE", "5")),
)


class ValidationError(Exception):
    def __init__(self, errors):
        super().__init__("Validation failed")
        self.errors = errors


def is_int(value):
    return isinstance(value, int) and not isinstance(value, bool)


def validate_book(data):
    if not isinstance(data, dict):
        raise BadRequest("Request body must be a JSON object")

    problems = {}
    book = {}

    for field in ("title", "author", "isbn"):
        value = data.get(field)
        if not isinstance(value, str) or not value.strip():
            problems[field] = "is required and must be a non-empty string"
        else:
            book[field] = value.strip()

    if "isbn" in book:
        normalized = book["isbn"].replace("-", "").upper()
        if ISBN_PATTERN.match(normalized):
            book["isbn"] = normalized
        else:
            problems["isbn"] = "must be a valid ISBN-10 or ISBN-13"

    year = data.get("published_year")
    if year is not None and (not is_int(year) or not 0 < year <= date.today().year):
        problems["published_year"] = f"must be an integer between 1 and {date.today().year}"
    book["published_year"] = year

    genre = data.get("genre")
    if isinstance(genre, str):
        book["genre"] = genre.strip() or None
    elif genre is None:
        book["genre"] = None
    else:
        problems["genre"] = "must be a string"

    copies = data.get("available_copies", 0)
    if not is_int(copies) or copies < 0:
        problems["available_copies"] = "must be a non-negative integer"
    book["available_copies"] = copies

    if problems:
        raise ValidationError(problems)
    return book


def serialize(row):
    return {
        **row,
        "created_at": row["created_at"].isoformat(),
        "updated_at": row["updated_at"].isoformat(),
    }


def json_body():
    data = request.get_json(silent=True)
    if data is None:
        raise BadRequest("Request body must be valid JSON with Content-Type: application/json")
    return data


@app.errorhandler(HTTPException)
def handle_http_error(error):
    return jsonify(error=error.description), error.code


@app.errorhandler(ValidationError)
def handle_validation_error(error):
    return jsonify(error=str(error), details=error.errors), 422


@app.errorhandler(errors.UniqueViolation)
def handle_unique_violation(_):
    return jsonify(error="A book with this ISBN already exists"), 409


@app.get("/health")
def health():
    try:
        with pool.connection(timeout=2) as conn:
            conn.execute("SELECT 1")
    except Exception:
        return jsonify(status="unavailable"), 503
    return jsonify(status="ok")


@app.get("/catalog")
def list_books():
    with pool.connection() as conn:
        rows = conn.execute(f"SELECT {BOOK_COLUMNS} FROM books ORDER BY id").fetchall()
    return jsonify([serialize(row) for row in rows])


@app.get("/catalog/<int:book_id>")
def get_book(book_id):
    with pool.connection() as conn:
        row = conn.execute(f"SELECT {BOOK_COLUMNS} FROM books WHERE id = %s", (book_id,)).fetchone()
    if row is None:
        raise NotFound(f"Book {book_id} not found")
    return jsonify(serialize(row))


@app.post("/catalog")
def create_book():
    book = validate_book(json_body())
    with pool.connection() as conn:
        row = conn.execute(
            f"""
            INSERT INTO books (title, author, isbn, published_year, genre, available_copies)
            VALUES (%(title)s, %(author)s, %(isbn)s, %(published_year)s, %(genre)s, %(available_copies)s)
            RETURNING {BOOK_COLUMNS}
            """,
            book,
        ).fetchone()
    return jsonify(serialize(row)), 201, {"Location": f"/catalog/{row['id']}"}


@app.put("/catalog/<int:book_id>")
def update_book(book_id):
    book = validate_book(json_body())
    with pool.connection() as conn:
        row = conn.execute(
            f"""
            UPDATE books
            SET title = %(title)s, author = %(author)s, isbn = %(isbn)s,
                published_year = %(published_year)s, genre = %(genre)s,
                available_copies = %(available_copies)s, updated_at = now()
            WHERE id = %(id)s
            RETURNING {BOOK_COLUMNS}
            """,
            {**book, "id": book_id},
        ).fetchone()
    if row is None:
        raise NotFound(f"Book {book_id} not found")
    return jsonify(serialize(row))


@app.delete("/catalog/<int:book_id>")
def delete_book(book_id):
    with pool.connection() as conn:
        deleted = conn.execute("DELETE FROM books WHERE id = %s", (book_id,)).rowcount
    if not deleted:
        raise NotFound(f"Book {book_id} not found")
    return "", 204
