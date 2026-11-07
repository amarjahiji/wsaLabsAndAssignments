import math
import os
from decimal import Decimal

import MySQLdb
from flask import Flask, jsonify, request
from flask_restful import Resource, Api, abort
from flask_mysqldb import MySQL

app = Flask(__name__)
api = Api(app)


app.config['MYSQL_HOST'] = os.getenv('MYSQL_HOST', '127.0.0.1')
app.config['MYSQL_PORT'] = int(os.getenv('MYSQL_PORT', '3306'))
app.config['MYSQL_USER'] = os.getenv('MYSQL_USER', 'store_user')
app.config['MYSQL_PASSWORD'] = os.getenv('MYSQL_PASSWORD', 'store_pass')
app.config['MYSQL_DB'] = os.getenv('MYSQL_DB', 'store_db')
app.config['MYSQL_CURSORCLASS'] = 'DictCursor'  # rows come back as dicts

mysql = MySQL(app)


def query(sql, params=(), one=False):
    try:
        cur = mysql.connection.cursor()
        cur.execute(sql, params)
        result = cur.fetchone() if one else list(cur.fetchall())
        cur.close()
        return result
    except MySQLdb.OperationalError as e:
        abort(503, message=f"Database unavailable: {e.args[-1]}")


def execute(sql, params=()):
    try:
        cur = mysql.connection.cursor()
        cur.execute(sql, params)
        mysql.connection.commit()
        last_id = cur.lastrowid
        cur.close()
        return last_id
    except MySQLdb.IntegrityError as e:
        mysql.connection.rollback()
        abort(400, message=f"Integrity error: {e.args[-1]}")
    except MySQLdb.OperationalError as e:
        abort(503, message=f"Database unavailable: {e.args[-1]}")


def serialize(row):
    row = dict(row)
    if isinstance(row.get('price'), Decimal):
        row['price'] = float(row['price'])
    return row

FIELDS = ('name', 'description', 'price', 'category_id')
MAX_PRICE = 99_999_999.99  # largest value DECIMAL(10, 2) can hold


def validate_product(data, partial=False):
    if not isinstance(data, dict):
        abort(400, message="Request body must be a JSON object")

    unknown = sorted(set(data) - set(FIELDS))
    if unknown:
        abort(400, message=f"Unknown or read-only field(s): {', '.join(unknown)}. "
                           f"Allowed: {', '.join(FIELDS)}")

    if partial:
        if not data:
            abort(400, message=f"Provide at least one of: {', '.join(FIELDS)}")
    else:
        missing = [f for f in ('name', 'price') if f not in data]
        if missing:
            abort(400, message=f"Missing required field(s): {', '.join(missing)}")

    clean = {}

    if 'name' in data:
        name = data['name']
        if not isinstance(name, str) or not name.strip():
            abort(400, message="'name' must be a non-empty string")
        if len(name.strip()) > 100:
            abort(400, message="'name' must be at most 100 characters")
        clean['name'] = name.strip()

    if 'description' in data:
        description = data['description']
        if description is not None and not isinstance(description, str):
            abort(400, message="'description' must be a string or null")
        clean['description'] = description

    if 'price' in data:
        price = data['price']
        if isinstance(price, bool) or not isinstance(price, (int, float)) \
                or not math.isfinite(price):
            abort(400, message="'price' must be a number")
        if price < 0 or price > MAX_PRICE:
            abort(400, message=f"'price' must be between 0 and {MAX_PRICE}")
        clean['price'] = round(price, 2)

    if 'category_id' in data:
        category_id = data['category_id']
        if category_id is not None:
            if isinstance(category_id, bool) or not isinstance(category_id, int):
                abort(400, message="'category_id' must be an integer or null")
            if not query("SELECT id FROM categories WHERE id = %s", (category_id,), one=True):
                abort(400, message=f"Category {category_id} does not exist")
        clean['category_id'] = category_id

    return clean


def query_arg(name, cast, default=None, minimum=None, maximum=None):
    raw = request.args.get(name)
    if raw is None or raw == '':
        return default
    try:
        value = cast(raw)
    except ValueError:
        kind = 'an integer' if cast is int else 'a number'
        abort(400, message=f"'{name}' must be {kind}")
    if cast is float and not math.isfinite(value):
        abort(400, message=f"'{name}' must be a number")
    if minimum is not None and value < minimum:
        abort(400, message=f"'{name}' must be >= {minimum}")
    if maximum is not None and value > maximum:
        abort(400, message=f"'{name}' must be <= {maximum}")
    return value


def escape_like(text):
    return text.replace('\\', '\\\\').replace('%', '\\%').replace('_', '\\_')


SELECT_PRODUCT = """
    SELECT p.id, p.name, p.description, p.price, p.category_id,
           c.name AS category_name
    FROM products p
    LEFT JOIN categories c ON c.id = p.category_id
"""

SORTABLE = {'id': 'p.id', 'name': 'p.name', 'price': 'p.price',
            'category_id': 'p.category_id'}


class ProductResources(Resource):

    def get(self, product_id=None):
        if product_id is not None:
            return serialize(self._get_or_404(product_id))
        return self.search()

    def post(self):
        data = validate_product(request.get_json(silent=True))
        columns = ', '.join(data)                 # column names from FIELDS only
        placeholders = ', '.join(['%s'] * len(data))
        new_id = execute(f"INSERT INTO products ({columns}) VALUES ({placeholders})",
                         tuple(data.values()))
        return serialize(self._get_or_404(new_id)), 201, {'Location': f'/products/{new_id}'}

    def put(self, product_id):
        self._get_or_404(product_id)
        data = validate_product(request.get_json(silent=True), partial=True)
        assignments = ', '.join(f"{column} = %s" for column in data)
        execute(f"UPDATE products SET {assignments} WHERE id = %s",
                (*data.values(), product_id))
        return serialize(self._get_or_404(product_id))

    def delete(self, product_id):
        product = self._get_or_404(product_id)
        execute("DELETE FROM products WHERE id = %s", (product_id,))
        return {'message': f"Product {product_id} deleted", 'product': serialize(product)}


    def search(self):
        where, params = [], []

        name = request.args.get('name', '').strip()
        if name:
            where.append("p.name LIKE %s")
            params.append(f"%{escape_like(name)}%")

        min_price = query_arg('min_price', float, minimum=0)
        max_price = query_arg('max_price', float, minimum=0)
        if min_price is not None and max_price is not None and min_price > max_price:
            abort(400, message="'min_price' cannot be greater than 'max_price'")
        if min_price is not None:
            where.append("p.price >= %s")
            params.append(min_price)
        if max_price is not None:
            where.append("p.price <= %s")
            params.append(max_price)

        category_id = query_arg('category_id', int, minimum=1)
        if category_id is not None:
            where.append("p.category_id = %s")
            params.append(category_id)

        where_sql = f" WHERE {' AND '.join(where)}" if where else ""

        sort_by = request.args.get('sort_by', 'id')
        if sort_by not in SORTABLE:
            abort(400, message=f"'sort_by' must be one of: {', '.join(SORTABLE)}")
        order = request.args.get('order', 'asc').lower()
        if order not in ('asc', 'desc'):
            abort(400, message="'order' must be 'asc' or 'desc'")
        order_sql = f" ORDER BY {SORTABLE[sort_by]} {order.upper()}"
        if sort_by != 'id':
            order_sql += ", p.id ASC"  # stable order for ties (same price, ...)

        total = query(f"SELECT COUNT(*) AS total FROM products p{where_sql}",
                      params, one=True)['total']

        result = {'total': total}
        paginate = 'page' in request.args or 'per_page' in request.args
        limit_sql = ""
        if paginate:
            page = query_arg('page', int, default=1, minimum=1)
            per_page = query_arg('per_page', int, default=10, minimum=1, maximum=100)
            limit_sql = " LIMIT %s OFFSET %s"
            params = params + [per_page, (page - 1) * per_page]
            total_pages = math.ceil(total / per_page)
            result['pagination'] = {
                'page': page,
                'per_page': per_page,
                'total_pages': total_pages,
                'has_prev': page > 1,
                'has_next': page < total_pages,
            }

        rows = query(SELECT_PRODUCT + where_sql + order_sql + limit_sql, params)
        result['products'] = [serialize(r) for r in rows]
        return result

    def _get_or_404(self, product_id):
        product = query(SELECT_PRODUCT + " WHERE p.id = %s", (product_id,), one=True)
        if not product:
            abort(404, message=f"Product {product_id} not found")
        return product


class ProductSearchResource(ProductResources):
    methods = ['GET']


api.add_resource(ProductResources, '/products', '/products/<int:product_id>')
api.add_resource(ProductSearchResource, '/products/search')


@app.errorhandler(404)
def not_found(_):
    return jsonify({'message': 'Resource not found'}), 404


if __name__ == '__main__':
    app.run(debug=True, port=5001)
