-- ============================================================================
-- Data Warehouse (schema: dw) - Modelagem Estrela (Star Schema)
-- Mantido separado do schema transacional (public) da aplicação REST.
-- ============================================================================

CREATE SCHEMA IF NOT EXISTS dw;

CREATE TABLE dw.dim_movies (
    movie_id INTEGER PRIMARY KEY,
    imdb_id VARCHAR(20) UNIQUE,
    title VARCHAR(255) NOT NULL,
    release_year INTEGER,
    primary_genre VARCHAR(80) NOT NULL,
    director VARCHAR(255),
    runtime_minutes INTEGER CHECK (runtime_minutes IS NULL OR runtime_minutes > 0),
    country VARCHAR(100),
    imdb_rating NUMERIC(3, 1) CHECK (imdb_rating IS NULL OR imdb_rating BETWEEN 0 AND 10),
    loaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dw.dim_genres (
    genre_id SERIAL PRIMARY KEY,
    genre_name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE dw.bridge_movie_genres (
    movie_id INTEGER NOT NULL REFERENCES dw.dim_movies(movie_id) ON DELETE CASCADE,
    genre_id INTEGER NOT NULL REFERENCES dw.dim_genres(genre_id) ON DELETE CASCADE,
    PRIMARY KEY (movie_id, genre_id)
);

CREATE TABLE dw.dim_users (
    user_id INTEGER PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    age INTEGER NOT NULL CHECK (age BETWEEN 10 AND 120),
    age_group VARCHAR(20) NOT NULL,
    age_group_order SMALLINT NOT NULL,
    country VARCHAR(100) NOT NULL,
    subscription_plan VARCHAR(50),
    signup_date DATE,
    loaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dw.fact_ratings (
    rating_id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES dw.dim_users(user_id),
    movie_id INTEGER NOT NULL REFERENCES dw.dim_movies(movie_id),
    rating NUMERIC(3, 1) NOT NULL CHECK (rating BETWEEN 0 AND 10),
    watched_at TIMESTAMPTZ NOT NULL,
    watched_year SMALLINT NOT NULL,
    watched_month SMALLINT NOT NULL,
    device VARCHAR(50),
    loaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dw.etl_runs (
    run_id BIGSERIAL PRIMARY KEY,
    started_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ NOT NULL,
    movies_loaded INTEGER NOT NULL,
    users_loaded INTEGER NOT NULL,
    ratings_loaded INTEGER NOT NULL,
    records_rejected INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL
);

CREATE INDEX idx_fact_ratings_movie_id ON dw.fact_ratings(movie_id);
CREATE INDEX idx_fact_ratings_user_id ON dw.fact_ratings(user_id);
CREATE INDEX idx_fact_ratings_watched_at ON dw.fact_ratings(watched_at);
CREATE INDEX idx_dim_users_country ON dw.dim_users(country);
CREATE INDEX idx_dim_users_age_group ON dw.dim_users(age_group_order, age_group);
