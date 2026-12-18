CREATE TABLE IF NOT EXISTS books (
    id     SERIAL PRIMARY KEY,
    title  TEXT NOT NULL,
    author TEXT NOT NULL,
    year   INT
);
INSERT INTO books (title, author, year) VALUES
  ('Clean Code', 'Robert C. Martin', 2008),
  ('The Pragmatic Programmer', 'Andrew Hunt', 1999),
  ('Designing Data-Intensive Applications', 'Martin Kleppmann', 2017),
  ('Building Microservices', 'Sam Newman', 2015),
  ('RESTful Web APIs', 'Leonard Richardson', 2013),
  ('Python Crash Course', 'Eric Matthes', 2015);
