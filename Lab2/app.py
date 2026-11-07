import os
from datetime import datetime, timedelta, timezone
from functools import wraps

import bcrypt
import jwt
from flask import Flask, g, jsonify, request
from flask_limiter import Limiter
from flask_limiter.util import get_remote_address
from flask_sqlalchemy import SQLAlchemy
from sqlalchemy import func

app = Flask(__name__)
app.config["SECRET_KEY"] = os.getenv("SECRET_KEY", "change-this-secret-key-in-production")
app.config["SQLALCHEMY_DATABASE_URI"] = os.getenv("DATABASE_URL", "sqlite:///ws2026.db")
app.config["SQLALCHEMY_TRACK_MODIFICATIONS"] = False
app.config["RATELIMIT_HEADERS_ENABLED"] = True

db = SQLAlchemy(app)
limiter = Limiter(key_func=get_remote_address, app=app, storage_uri="memory://")

ROLES = ("user", "editor", "admin")
JWT_ALGORITHM = "HS256"
JWT_EXPIRATION = timedelta(hours=1)


class User(db.Model):
    __tablename__ = "users"

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    username = db.Column(db.String(100), nullable=False, unique=True)
    password = db.Column(db.String(255), nullable=False)
    role = db.Column(db.Enum(*ROLES, name="user_role"), nullable=False, default="user", server_default="user")
    created_at = db.Column(db.DateTime, server_default=func.now())

    def to_dict(self):
        return {
            "id": self.id,
            "username": self.username,
            "role": self.role,
            "created_at": self.created_at.isoformat() if self.created_at else None,
        }


def hash_password(password):
    return bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")


def check_password(password, hashed):
    try:
        return bcrypt.checkpw(password.encode("utf-8"), hashed.encode("utf-8"))
    except ValueError:
        return False


def generate_token(user):
    now = datetime.now(timezone.utc)
    payload = {
        "sub": str(user.id),
        "username": user.username,
        "role": user.role,
        "iat": now,
        "exp": now + JWT_EXPIRATION,
    }
    return jwt.encode(payload, app.config["SECRET_KEY"], algorithm=JWT_ALGORITHM)


def error(message, status):
    return jsonify({"error": message}), status


def token_required(f):
    @wraps(f)
    def decorated(*args, **kwargs):
        auth_header = request.headers.get("Authorization", "")
        parts = auth_header.split()
        if len(parts) != 2 or parts[0].lower() != "bearer":
            return error("Missing or malformed Authorization header. Expected: Bearer <token>", 401)
        try:
            payload = jwt.decode(parts[1], app.config["SECRET_KEY"], algorithms=[JWT_ALGORITHM])
        except jwt.ExpiredSignatureError:
            return error("Token has expired", 401)
        except jwt.InvalidTokenError:
            return error("Invalid token", 401)
        user = db.session.get(User, int(payload["sub"])) if str(payload.get("sub", "")).isdigit() else None
        if user is None:
            return error("User for this token no longer exists", 401)
        g.current_user = {"id": user.id, "username": payload["username"], "role": payload["role"]}
        return f(*args, **kwargs)
    return decorated


def role_required(*allowed_roles):
    def decorator(f):
        @wraps(f)
        @token_required
        def decorated(*args, **kwargs):
            if g.current_user["role"] not in allowed_roles:
                return error(f"Forbidden: requires role {' or '.join(allowed_roles)}", 403)
            return f(*args, **kwargs)
        return decorated
    return decorator


admin_required = role_required("admin")
editor_required = role_required("editor", "admin")


def parse_positive_int(name, default, maximum=None):
    raw = request.args.get(name)
    if raw is None or raw == "":
        return default, None
    if not raw.isdigit() or int(raw) < 1:
        return None, f"'{name}' must be a positive integer"
    value = int(raw)
    if maximum is not None and value > maximum:
        return None, f"'{name}' must be at most {maximum}"
    return value, None


@app.get("/api/users")
def list_users():
    query = db.select(User)

    role = request.args.get("role")
    if role:
        if role not in ROLES:
            return error(f"'role' must be one of: {', '.join(ROLES)}", 400)
        query = query.where(User.role == role)

    username = request.args.get("username", "").strip()
    if username:
        query = query.where(User.username.ilike(f"%{username}%"))

    query = query.order_by(User.id)

    if "page" not in request.args and "per_page" not in request.args:
        users = db.session.execute(query).scalars().all()
        return jsonify({"total": len(users), "users": [u.to_dict() for u in users]}), 200

    page, err = parse_positive_int("page", 1)
    if err:
        return error(err, 400)
    per_page, err = parse_positive_int("per_page", 10, maximum=100)
    if err:
        return error(err, 400)

    pagination = db.paginate(query, page=page, per_page=per_page, error_out=False)
    return jsonify({
        "total": pagination.total,
        "page": pagination.page,
        "per_page": pagination.per_page,
        "pages": pagination.pages,
        "has_next": pagination.has_next,
        "has_prev": pagination.has_prev,
        "users": [u.to_dict() for u in pagination.items],
    }), 200


@app.post("/auth/login")
@limiter.limit("5 per minute")
def login():
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return error("Request body must be a JSON object", 400)

    username = data.get("username")
    password = data.get("password")
    if not isinstance(username, str) or not isinstance(password, str) or not username or not password:
        return error("'username' and 'password' are required", 400)

    user = db.session.execute(db.select(User).filter_by(username=username)).scalar_one_or_none()
    if user is None or not check_password(password, user.password):
        return error("Invalid username or password", 401)

    return jsonify({
        "token": generate_token(user),
        "token_type": "Bearer",
        "expires_in": int(JWT_EXPIRATION.total_seconds()),
        "user": user.to_dict(),
    }), 200


@app.post("/api/users")
@limiter.limit("10 per minute")
@editor_required
def create_user():
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return error("Request body must be a JSON object", 400)

    username = data.get("username")
    password = data.get("password")
    role = data.get("role", "user")

    if not isinstance(username, str) or not 3 <= len(username.strip()) <= 100:
        return error("'username' must be a string of 3-100 characters", 400)
    if not isinstance(password, str) or len(password) < 6:
        return error("'password' must be a string of at least 6 characters", 400)
    if len(password.encode("utf-8")) > 72:
        return error("'password' must be at most 72 bytes", 400)
    if role not in ROLES:
        return error(f"'role' must be one of: {', '.join(ROLES)}", 400)
    if role == "admin" and g.current_user["role"] != "admin":
        return error("Forbidden: only admins can create admin users", 403)

    username = username.strip()
    if db.session.execute(db.select(User).filter_by(username=username)).scalar_one_or_none():
        return error(f"Username '{username}' is already taken", 409)

    user = User(username=username, password=hash_password(password), role=role)
    db.session.add(user)
    db.session.commit()
    return jsonify(user.to_dict()), 201


@app.delete("/api/users/<int:user_id>")
@admin_required
def delete_user(user_id):
    user = db.session.get(User, user_id)
    if user is None:
        return error(f"User {user_id} not found", 404)
    if user.id == g.current_user["id"]:
        return error("Admins cannot delete their own account", 400)

    deleted = user.to_dict()
    db.session.delete(user)
    db.session.commit()
    return jsonify({"message": f"User {user_id} deleted", "user": deleted}), 200


@app.errorhandler(429)
def rate_limit_exceeded(e):
    return jsonify({
        "error": "Too many requests",
        "message": f"Rate limit exceeded ({e.description}). Please wait and try again.",
        "status": 429,
    }), 429


@app.errorhandler(404)
def not_found(_):
    return error("Resource not found", 404)


@app.errorhandler(405)
def method_not_allowed(_):
    return error("Method not allowed", 405)


def init_db():
    with app.app_context():
        db.create_all()
        admin_username = os.getenv("ADMIN_USERNAME", "admin")
        if not db.session.execute(db.select(User).filter_by(username=admin_username)).scalar_one_or_none():
            admin_password = os.getenv("ADMIN_PASSWORD", "admin123")
            db.session.add(User(username=admin_username, password=hash_password(admin_password), role="admin"))
            db.session.commit()


init_db()


if __name__ == "__main__":
    app.run(debug=True, port=5001)
