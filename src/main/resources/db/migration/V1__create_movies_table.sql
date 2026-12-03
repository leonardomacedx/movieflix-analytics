CREATE TABLE movies (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    synopsis VARCHAR(2000),
    genre VARCHAR(80),
    release_year INTEGER,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 0 AND 10)
);
