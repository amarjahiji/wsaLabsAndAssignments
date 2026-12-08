from flask import Flask, jsonify
from flask_cors import CORS

app = Flask(__name__)
CORS(app)

movies = [
    {"id": 1, "title": "The Shawshank Redemption", "year": 1994, "rating": 9.3},
    {"id": 2, "title": "The Godfather", "year": 1972, "rating": 9.2},
    {"id": 3, "title": "The Dark Knight", "year": 2008, "rating": 9.0},
    {"id": 4, "title": "Pulp Fiction", "year": 1994, "rating": 8.9},
    {"id": 5, "title": "Schindler's List", "year": 1993, "rating": 8.9},
    {"id": 6, "title": "Inception", "year": 2010, "rating": 8.8},
    {"id": 7, "title": "The Matrix", "year": 1999, "rating": 8.7},
    {"id": 8, "title": "Fight Club", "year": 1999, "rating": 8.8},
    {"id": 9, "title": "Forrest Gump", "year": 1994, "rating": 8.8},
    {"id": 10, "title": "The Lord of the Rings: The Return of the King", "year": 2003, "rating": 9.0},
    {"id": 11, "title": "Test", "year": 2024, "rating": 10.0}
]

@app.route('/api/movies', methods=['GET'])
def get_movies():
    return jsonify(movies), 200

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)

