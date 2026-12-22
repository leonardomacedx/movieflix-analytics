-- ============================================================================
-- MovieFlix Analytics - Consultas Analíticas sobre o Data Mart (dm) e DW (dw)
-- Execução recomendada via Docker:
--   docker compose exec -T db psql -U movieflix -d movieflix -f - < data/sql/analytical_queries.sql
-- ============================================================================

\echo '=== 1. Quais os 5 filmes mais populares? ==='
SELECT
    movie_id,
    title,
    primary_genre,
    release_year,
    total_ratings,
    distinct_users,
    avg_rating,
    imdb_rating
FROM dm.vw_movie_popularity
LIMIT 5;

\echo '=== 2. Qual gênero tem a melhor avaliação média? ==='
SELECT
    genre,
    total_movies,
    total_ratings,
    avg_rating
FROM dm.vw_genre_performance;

\echo '=== 3. Qual país assiste mais filmes? ==='
SELECT
    country,
    total_ratings,
    active_users,
    distinct_movies_watched,
    avg_rating
FROM dm.vw_ratings_by_country;

\echo '=== 4. Nota média por faixa etária dos usuários ==='
SELECT
    age_group,
    total_users,
    total_ratings,
    avg_rating,
    min_rating,
    max_rating
FROM dm.vw_avg_rating_by_age_group;

\echo '=== 5. Top 10 filmes mais bem avaliados por gênero (exemplo: Drama e Sci-Fi) ==='
SELECT
    genre,
    rank_in_genre,
    title,
    release_year,
    avg_rating,
    total_ratings,
    imdb_rating
FROM dm.vw_top_10_movies_by_genre
WHERE genre IN ('Drama', 'Sci-Fi')
ORDER BY genre ASC, rank_in_genre ASC;

\echo '=== 6. Bônus: Consumo e nota média por dispositivo e plano de assinatura ==='
SELECT
    f.device,
    u.subscription_plan,
    COUNT(f.rating_id) AS total_ratings,
    ROUND(AVG(f.rating), 2) AS avg_rating
FROM dw.fact_ratings f
JOIN dw.dim_users u ON u.user_id = f.user_id
GROUP BY f.device, u.subscription_plan
ORDER BY total_ratings DESC, f.device ASC;

\echo '=== 7. Auditoria: Histórico de execuções do ETL ==='
SELECT
    run_id,
    started_at,
    finished_at,
    movies_loaded,
    users_loaded,
    ratings_loaded,
    records_rejected,
    status
FROM dw.etl_runs
ORDER BY run_id DESC
LIMIT 5;
