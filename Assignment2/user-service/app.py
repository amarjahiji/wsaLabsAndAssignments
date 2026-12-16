import os
import re
from datetime import datetime, timezone

from bson import ObjectId
from bson.errors import InvalidId
from flask import Flask, jsonify, request
from pymongo import MongoClient, ReturnDocument
from pymongo.errors import DuplicateKeyError, PyMongoError
from werkzeug.exceptions import BadRequest, HTTPException, NotFound

EMAIL_PATTERN = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")

app = Flask(__name__)

client = MongoClient(
    host=os.environ["DB_HOST"],
    port=int(os.environ.get("DB_PORT", "27017")),
    username=os.environ["DB_USER"],
    password=os.environ["DB_PASS"],
    authSource="admin",
    serverSelectionTimeoutMS=5000,
    tz_aware=True,
)
users = client[os.environ["DB_NAME"]]["users"]
users.create_index("email", unique=True)


class ValidationError(Exception):
    def __init__(self, errors):
        super().__init__("Validation failed")
        self.errors = errors


def optional_string(data, field, problems):
    value = data.get(field)
    if value is None:
        return None
    if not isinstance(value, str):
        problems[field] = "must be a string"
        return None
    return value.strip() or None


def validate_user(data):
    if not isinstance(data, dict):
        raise BadRequest("Request body must be a JSON object")

    problems = {}
    user = {}

    name = data.get("name")
    if not isinstance(name, str) or not name.strip():
        problems["name"] = "is required and must be a non-empty string"
    else:
        user["name"] = name.strip()

    email = data.get("email")
    if not isinstance(email, str) or not EMAIL_PATTERN.match(email.strip()):
        problems["email"] = "is required and must be a valid email address"
    else:
        user["email"] = email.strip().lower()

    user["phone"] = optional_string(data, "phone", problems)
    user["address"] = optional_string(data, "address", problems)

    if problems:
        raise ValidationError(problems)
    return user


def parse_id(user_id):
    try:
        return ObjectId(user_id)
    except InvalidId:
        raise NotFound(f"User {user_id} not found")


def serialize(document):
    return {
        "id": str(document["_id"]),
        "name": document["name"],
        "email": document["email"],
        "phone": document.get("phone"),
        "address": document.get("address"),
        "created_at": document["created_at"].isoformat(),
        "updated_at": document["updated_at"].isoformat(),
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


@app.errorhandler(DuplicateKeyError)
def handle_duplicate_key(_):
    return jsonify(error="A user with this email already exists"), 409


@app.get("/health")
def health():
    try:
        client.admin.command("ping")
    except PyMongoError:
        return jsonify(status="unavailable"), 503
    return jsonify(status="ok")


@app.get("/users")
def list_users():
    return jsonify([serialize(doc) for doc in users.find().sort("created_at", 1)])


@app.get("/users/<user_id>")
def get_user(user_id):
    document = users.find_one({"_id": parse_id(user_id)})
    if document is None:
        raise NotFound(f"User {user_id} not found")
    return jsonify(serialize(document))


@app.post("/users")
def create_user():
    user = validate_user(json_body())
    now = datetime.now(timezone.utc)
    user.update(created_at=now, updated_at=now)
    result = users.insert_one(user)
    user["_id"] = result.inserted_id
    return jsonify(serialize(user)), 201, {"Location": f"/users/{result.inserted_id}"}


@app.put("/users/<user_id>")
def update_user(user_id):
    object_id = parse_id(user_id)
    user = validate_user(json_body())
    document = users.find_one_and_update(
        {"_id": object_id},
        {"$set": {**user, "updated_at": datetime.now(timezone.utc)}},
        return_document=ReturnDocument.AFTER,
    )
    if document is None:
        raise NotFound(f"User {user_id} not found")
    return jsonify(serialize(document))


@app.delete("/users/<user_id>")
def delete_user(user_id):
    result = users.delete_one({"_id": parse_id(user_id)})
    if not result.deleted_count:
        raise NotFound(f"User {user_id} not found")
    return "", 204
