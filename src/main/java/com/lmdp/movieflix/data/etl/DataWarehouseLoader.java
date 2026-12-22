package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.CleanMovie;
import com.lmdp.movieflix.data.model.CleanRating;
import com.lmdp.movieflix.data.model.CleanUser;
import com.lmdp.movieflix.data.model.EtlReport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Etapa Load (L) do ETL utilizando JDBC puro (PreparedStatement + batch + transação explícita).
 * Todas as operações são idempotentes via UPSERT (ON CONFLICT DO UPDATE).
 */
public class DataWarehouseLoader {

    private static final String UPSERT_MOVIE_SQL = """
            INSERT INTO dw.dim_movies (
                movie_id, imdb_id, title, release_year, primary_genre,
                director, runtime_minutes, country, imdb_rating, loaded_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (movie_id) DO UPDATE SET
                imdb_id = EXCLUDED.imdb_id,
                title = EXCLUDED.title,
                release_year = EXCLUDED.release_year,
                primary_genre = EXCLUDED.primary_genre,
                director = EXCLUDED.director,
                runtime_minutes = EXCLUDED.runtime_minutes,
                country = EXCLUDED.country,
                imdb_rating = EXCLUDED.imdb_rating,
                loaded_at = NOW()
            """;

    private static final String INSERT_GENRE_SQL = """
            INSERT INTO dw.dim_genres (genre_name)
            VALUES (?)
            ON CONFLICT (genre_name) DO NOTHING
            """;

    private static final String SELECT_GENRES_SQL = """
            SELECT genre_id, genre_name FROM dw.dim_genres
            """;

    private static final String DELETE_MOVIE_GENRES_SQL = """
            DELETE FROM dw.bridge_movie_genres WHERE movie_id = ?
            """;

    private static final String INSERT_MOVIE_GENRE_SQL = """
            INSERT INTO dw.bridge_movie_genres (movie_id, genre_id)
            VALUES (?, ?)
            ON CONFLICT (movie_id, genre_id) DO NOTHING
            """;

    private static final String UPSERT_USER_SQL = """
            INSERT INTO dw.dim_users (
                user_id, full_name, email, age, age_group, age_group_order,
                country, subscription_plan, signup_date, loaded_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (user_id) DO UPDATE SET
                full_name = EXCLUDED.full_name,
                email = EXCLUDED.email,
                age = EXCLUDED.age,
                age_group = EXCLUDED.age_group,
                age_group_order = EXCLUDED.age_group_order,
                country = EXCLUDED.country,
                subscription_plan = EXCLUDED.subscription_plan,
                signup_date = EXCLUDED.signup_date,
                loaded_at = NOW()
            """;

    private static final String UPSERT_RATING_SQL = """
            INSERT INTO dw.fact_ratings (
                rating_id, user_id, movie_id, rating, watched_at,
                watched_year, watched_month, device, loaded_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (rating_id) DO UPDATE SET
                user_id = EXCLUDED.user_id,
                movie_id = EXCLUDED.movie_id,
                rating = EXCLUDED.rating,
                watched_at = EXCLUDED.watched_at,
                watched_year = EXCLUDED.watched_year,
                watched_month = EXCLUDED.watched_month,
                device = EXCLUDED.device,
                loaded_at = NOW()
            """;

    private static final String INSERT_ETL_RUN_SQL = """
            INSERT INTO dw.etl_runs (
                started_at, finished_at, movies_loaded, users_loaded,
                ratings_loaded, records_rejected, status
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    public void loadAll(
            Connection connection,
            List<CleanMovie> movies,
            List<CleanUser> users,
            List<CleanRating> ratings,
            EtlReport report
    ) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            upsertMovies(connection, movies);
            syncMovieGenres(connection, movies);
            upsertUsers(connection, users);
            upsertRatings(connection, ratings);
            insertEtlRun(connection, report, "SUCCESS");
            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                e.addSuppressed(rollbackEx);
            }
            throw e;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    private void upsertMovies(Connection connection, List<CleanMovie> movies) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPSERT_MOVIE_SQL)) {
            for (CleanMovie movie : movies) {
                ps.setInt(1, movie.movieId());
                setNullableString(ps, 2, movie.imdbId());
                ps.setString(3, movie.title());
                setNullableInt(ps, 4, movie.releaseYear());
                ps.setString(5, movie.primaryGenre());
                setNullableString(ps, 6, movie.director());
                setNullableInt(ps, 7, movie.runtimeMinutes());
                setNullableString(ps, 8, movie.country());
                if (movie.imdbRating() != null) {
                    ps.setBigDecimal(9, movie.imdbRating());
                } else {
                    ps.setNull(9, Types.NUMERIC);
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void syncMovieGenres(Connection connection, List<CleanMovie> movies) throws SQLException {
        Set<String> allGenres = new LinkedHashSet<>();
        for (CleanMovie movie : movies) {
            allGenres.addAll(movie.genres());
        }

        try (PreparedStatement ps = connection.prepareStatement(INSERT_GENRE_SQL)) {
            for (String genre : allGenres) {
                ps.setString(1, genre);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        Map<String, Integer> genreIds = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(SELECT_GENRES_SQL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                genreIds.put(rs.getString("genre_name"), rs.getInt("genre_id"));
            }
        }

        try (PreparedStatement deletePs = connection.prepareStatement(DELETE_MOVIE_GENRES_SQL);
             PreparedStatement insertPs = connection.prepareStatement(INSERT_MOVIE_GENRE_SQL)) {
            for (CleanMovie movie : movies) {
                deletePs.setInt(1, movie.movieId());
                deletePs.addBatch();
                for (String genre : movie.genres()) {
                    Integer genreId = genreIds.get(genre);
                    if (genreId != null) {
                        insertPs.setInt(1, movie.movieId());
                        insertPs.setInt(2, genreId);
                        insertPs.addBatch();
                    }
                }
            }
            deletePs.executeBatch();
            insertPs.executeBatch();
        }
    }

    private void upsertUsers(Connection connection, List<CleanUser> users) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPSERT_USER_SQL)) {
            for (CleanUser user : users) {
                ps.setInt(1, user.userId());
                ps.setString(2, user.fullName());
                setNullableString(ps, 3, user.email());
                ps.setInt(4, user.age());
                ps.setString(5, user.ageGroup());
                ps.setShort(6, user.ageGroupOrder());
                ps.setString(7, user.country());
                setNullableString(ps, 8, user.subscriptionPlan());
                if (user.signupDate() != null) {
                    ps.setDate(9, Date.valueOf(user.signupDate()));
                } else {
                    ps.setNull(9, Types.DATE);
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void upsertRatings(Connection connection, List<CleanRating> ratings) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPSERT_RATING_SQL)) {
            for (CleanRating rating : ratings) {
                OffsetDateTime utcWatchedAt = rating.watchedAt().withOffsetSameInstant(ZoneOffset.UTC);
                ps.setInt(1, rating.ratingId());
                ps.setInt(2, rating.userId());
                ps.setInt(3, rating.movieId());
                ps.setBigDecimal(4, rating.rating());
                ps.setObject(5, utcWatchedAt);
                ps.setShort(6, (short) utcWatchedAt.getYear());
                ps.setShort(7, (short) utcWatchedAt.getMonthValue());
                setNullableString(ps, 8, rating.device());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertEtlRun(Connection connection, EtlReport report, String status) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT_ETL_RUN_SQL)) {
            ps.setTimestamp(1, Timestamp.from(report.startedAt()));
            ps.setTimestamp(2, Timestamp.from(report.finishedAt()));
            ps.setInt(3, report.moviesLoaded());
            ps.setInt(4, report.usersLoaded());
            ps.setInt(5, report.ratingsLoaded());
            ps.setInt(6, report.recordsRejected());
            ps.setString(7, status);
            ps.executeUpdate();
        }
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value != null) {
            ps.setString(index, value);
        } else {
            ps.setNull(index, Types.VARCHAR);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }
}
