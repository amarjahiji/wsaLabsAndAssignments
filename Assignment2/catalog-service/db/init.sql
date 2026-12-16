CREATE TABLE IF NOT EXISTS books (
    id               SERIAL PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    author           VARCHAR(255) NOT NULL,
    isbn             VARCHAR(17)  NOT NULL UNIQUE,
    published_year   INTEGER,
    genre            VARCHAR(100),
    available_copies INTEGER      NOT NULL DEFAULT 0 CHECK (available_copies >= 0),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
