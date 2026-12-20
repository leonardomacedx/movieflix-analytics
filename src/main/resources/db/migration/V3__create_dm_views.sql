-- ============================================================================
-- Data Mart (schema: dm) - Visões de negócio sobre o Data Warehouse (dw)
-- ============================================================================

CREATE SCHEMA IF NOT EXISTS dm;

-- 1. Top 10 filmes mais bem avaliados por gênero
CREATE OR REPLACE VIEW dm.vw_top_10_movies_by_genre AS
WITH ranked_movies AS (
    SELECT
        g.genre_name AS genre,
        m.movie_id,
        m.title,
        m.release_year,
        ROUND(AVG(f.rating), 2) AS avg_rating,
        COUNT(f.rating_id) AS total_ratings,
        m.imdb_rating,
        ROW_NUMBER() OVER (
            PARTITION BY g.genre_name
            ORDER BY AVG(f.rating) DESC, COUNT(f.rating_id) DESC, m.title ASC
        ) AS rank_in_genre
    FROM dw.fact_ratings f
    JOIN dw.dim_movies m ON m.movie_id = f.movie_id
    JOIN dw.bridge_movie_genres bg ON bg.movie_id = m.movie_id
    JOIN dw.dim_genres g ON g.genre_id = bg.genre_id
    GROUP BY g.genre_name, m.movie_id, m.title, m.release_year, m.imdb_rating
)
SELECT
    genre,
    rank_in_genre,
    movie_id,
    title,
    release_year,
    avg_rating,
    total_ratings,
    imdb_rating
FROM ranked_movies
WHERE rank_in_genre <= 10
ORDER BY genre ASC, rank_in_genre ASC;

-- 2. Nota média por faixa etária dos usuários
CREATE OR REPLACE VIEW dm.vw_avg_rating_by_age_group AS
SELECT
    u.age_group,
    u.age_group_order,
    COUNT(DISTINCT u.user_id) AS total_users,
    COUNT(f.rating_id) AS total_ratings,
    ROUND(AVG(f.rating), 2) AS avg_rating,
    MIN(f.rating) AS min_rating,
    MAX(f.rating) AS max_rating
FROM dw.fact_ratings f
JOIN dw.dim_users u ON u.user_id = f.user_id
GROUP BY u.age_group, u.age_group_order
ORDER BY u.age_group_order ASC;

-- 3. Número de avaliações por país
CREATE OR REPLACE VIEW dm.vw_ratings_by_country AS
SELECT
    u.country,
    COUNT(f.rating_id) AS total_ratings,
    COUNT(DISTINCT u.user_id) AS active_users,
    COUNT(DISTINCT f.movie_id) AS distinct_movies_watched,
    ROUND(AVG(f.rating), 2) AS avg_rating
FROM dw.fact_ratings f
JOIN dw.dim_users u ON u.user_id = f.user_id
GROUP BY u.country
ORDER BY total_ratings DESC, u.country ASC;

-- 4. Popularidade geral dos filmes (base para Top 5 filmes mais populares)
CREATE OR REPLACE VIEW dm.vw_movie_popularity AS
SELECT
    m.movie_id,
    m.title,
    m.primary_genre,
    m.release_year,
    COUNT(f.rating_id) AS total_ratings,
    COUNT(DISTINCT f.user_id) AS distinct_users,
    ROUND(AVG(f.rating), 2) AS avg_rating,
    m.imdb_rating
FROM dw.fact_ratings f
JOIN dw.dim_movies m ON m.movie_id = f.movie_id
GROUP BY m.movie_id, m.title, m.primary_genre, m.release_year, m.imdb_rating
ORDER BY total_ratings DESC, avg_rating DESC, m.title ASC;

-- 5. Desempenho consolidado por gênero (base para melhor gênero por avaliação média)
CREATE OR REPLACE VIEW dm.vw_genre_performance AS
SELECT
    g.genre_name AS genre,
    COUNT(DISTINCT m.movie_id) AS total_movies,
    COUNT(f.rating_id) AS total_ratings,
    ROUND(AVG(f.rating), 2) AS avg_rating
FROM dw.fact_ratings f
JOIN dw.dim_movies m ON m.movie_id = f.movie_id
JOIN dw.bridge_movie_genres bg ON bg.movie_id = m.movie_id
JOIN dw.dim_genres g ON g.genre_id = bg.genre_id
GROUP BY g.genre_name
ORDER BY avg_rating DESC, total_ratings DESC, g.genre_name ASC;
