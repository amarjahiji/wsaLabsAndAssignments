import os
from flask import Flask, jsonify
from flask_cors import CORS
import psycopg2
from psycopg2.extras import RealDictCursor

app = Flask(__name__)
CORS(app)

# Read DB connection info from environment variables
#DB_HOST = os.getenv("DB_HOST", "localhost")
DB_HOST = os.getenv("DB_HOST", "movie-microservices-db")  # default to the service name in docker-compose
DB_PORT = os.getenv("DB_PORT", "5432")
DB_NAME = os.getenv("DB_NAME", "moviesdb")
DB_USER = os.getenv("DB_USER", "admin")
DB_PASSWORD = os.getenv("DB_PASSWORD", "admin123")

def get_db_connection():
    conn = psycopg2.connect(
        host=DB_HOST,
        port=DB_PORT,
        dbname=DB_NAME,
        user=DB_USER,
        password=DB_PASSWORD,
        cursor_factory=RealDictCursor  # returns rows as dictionaries
    )
    return conn

@app.route('/api/movies', methods=['GET'])
def get_movies():
    conn = get_db_connection()
    cur = conn.cursor()
    cur.execute("SELECT id, title, year, rating FROM movies;")
    movies = cur.fetchall()
    cur.close()
    conn.close()
    return jsonify(movies), 200

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
