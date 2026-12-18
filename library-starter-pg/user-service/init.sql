CREATE TABLE IF NOT EXISTS users (
    id    TEXT PRIMARY KEY,
    name  TEXT NOT NULL,
    email TEXT NOT NULL
);
INSERT INTO users (id, name, email) VALUES
  ('u1', 'Alice Martin', 'alice@example.com'),
  ('u2', 'Bob Keller',   'bob@example.com'),
  ('u3', 'Carla Diaz',   'carla@example.com');
