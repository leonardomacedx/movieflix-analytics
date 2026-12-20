package com.lmdp.movieflix.analytics.repository;

import com.lmdp.movieflix.analytics.dto.AgeGroupRatingResponse;
import com.lmdp.movieflix.analytics.dto.AnalyticsSummaryResponse;
import com.lmdp.movieflix.analytics.dto.CountryRatingsResponse;
import com.lmdp.movieflix.analytics.dto.GenrePerformanceResponse;
import com.lmdp.movieflix.analytics.dto.PopularMovieResponse;
import com.lmdp.movieflix.analytics.dto.TopMovieByGenreResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Repositório analítico via JDBC consultando exclusivamente as VIEWs do Data Mart (schema dm)
 * e métricas agregadas do Data Warehouse (schema dw).
 */
@ApplicationScoped
public class AnalyticsRepository {

    private final DataSource dataSource;

    @Inject
    public AnalyticsRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public AnalyticsSummaryResponse findSummary() {
        String countsSql = """
                SELECT
                    (SELECT COUNT(*) FROM dw.dim_movies) AS total_movies,
                    (SELECT COUNT(*) FROM dw.dim_users) AS total_users,
                    (SELECT COUNT(*) FROM dw.fact_ratings) AS total_ratings,
                    (SELECT ROUND(AVG(rating), 2) FROM dw.fact_ratings) AS overall_avg_rating,
                    (SELECT country FROM dm.vw_ratings_by_country LIMIT 1) AS top_country,
                    (SELECT genre FROM dm.vw_genre_performance LIMIT 1) AS best_genre
                """;

        String genresSql = """
                SELECT genre_name
                FROM dw.dim_genres
                ORDER BY genre_name ASC
                """;

        try (Connection conn = dataSource.getConnection()) {
            long totalMovies = 0;
            long totalUsers = 0;
            long totalRatings = 0;
            BigDecimal overallAvgRating = null;
            String topCountry = null;
            String bestGenre = null;

            try (PreparedStatement ps = conn.prepareStatement(countsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalMovies = rs.getLong("total_movies");
                    totalUsers = rs.getLong("total_users");
                    totalRatings = rs.getLong("total_ratings");
                    overallAvgRating = rs.getBigDecimal("overall_avg_rating");
                    topCountry = rs.getString("top_country");
                    bestGenre = rs.getString("best_genre");
                }
            }

            List<String> genres = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(genresSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    genres.add(rs.getString("genre_name"));
                }
            }

            return new AnalyticsSummaryResponse(
                    totalMovies,
                    totalUsers,
                    totalRatings,
                    overallAvgRating,
                    topCountry,
                    bestGenre,
                    genres
            );
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar resumo analítico do Data Mart", e);
        }
    }

    public List<PopularMovieResponse> findPopularMovies(int limit) {
        String sql = """
                SELECT movie_id, title, primary_genre, release_year,
                       total_ratings, distinct_users, avg_rating, imdb_rating
                FROM dm.vw_movie_popularity
                LIMIT ?
                """;

        List<PopularMovieResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new PopularMovieResponse(
                            rs.getInt("movie_id"),
                            rs.getString("title"),
                            rs.getString("primary_genre"),
                            (Integer) rs.getObject("release_year"),
                            rs.getLong("total_ratings"),
                            rs.getLong("distinct_users"),
                            rs.getBigDecimal("avg_rating"),
                            rs.getBigDecimal("imdb_rating")
                    ));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar filmes mais populares no Data Mart", e);
        }
    }

    public List<GenrePerformanceResponse> findGenrePerformance() {
        String sql = """
                SELECT genre, total_movies, total_ratings, avg_rating
                FROM dm.vw_genre_performance
                """;

        List<GenrePerformanceResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(new GenrePerformanceResponse(
                        rs.getString("genre"),
                        rs.getLong("total_movies"),
                        rs.getLong("total_ratings"),
                        rs.getBigDecimal("avg_rating")
                ));
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar desempenho por gênero no Data Mart", e);
        }
    }

    public List<CountryRatingsResponse> findRatingsByCountry() {
        String sql = """
                SELECT country, total_ratings, active_users, distinct_movies_watched, avg_rating
                FROM dm.vw_ratings_by_country
                """;

        List<CountryRatingsResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(new CountryRatingsResponse(
                        rs.getString("country"),
                        rs.getLong("total_ratings"),
                        rs.getLong("active_users"),
                        rs.getLong("distinct_movies_watched"),
                        rs.getBigDecimal("avg_rating")
                ));
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar avaliações por país no Data Mart", e);
        }
    }

    public List<AgeGroupRatingResponse> findAvgRatingByAgeGroup() {
        String sql = """
                SELECT age_group, age_group_order, total_users, total_ratings,
                       avg_rating, min_rating, max_rating
                FROM dm.vw_avg_rating_by_age_group
                """;

        List<AgeGroupRatingResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(new AgeGroupRatingResponse(
                        rs.getString("age_group"),
                        rs.getShort("age_group_order"),
                        rs.getLong("total_users"),
                        rs.getLong("total_ratings"),
                        rs.getBigDecimal("avg_rating"),
                        rs.getBigDecimal("min_rating"),
                        rs.getBigDecimal("max_rating")
                ));
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar nota média por faixa etária no Data Mart", e);
        }
    }

    public List<TopMovieByGenreResponse> findTopMoviesByGenre(String genreFilter) {
        boolean hasFilter = genreFilter != null && !genreFilter.isBlank();
        String sql = hasFilter
                ? """
                  SELECT genre, rank_in_genre, movie_id, title, release_year,
                         avg_rating, total_ratings, imdb_rating
                  FROM dm.vw_top_10_movies_by_genre
                  WHERE LOWER(genre) = LOWER(?)
                  ORDER BY rank_in_genre ASC
                  """
                : """
                  SELECT genre, rank_in_genre, movie_id, title, release_year,
                         avg_rating, total_ratings, imdb_rating
                  FROM dm.vw_top_10_movies_by_genre
                  ORDER BY genre ASC, rank_in_genre ASC
                  """;

        List<TopMovieByGenreResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasFilter) {
                ps.setString(1, genreFilter.strip());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new TopMovieByGenreResponse(
                            rs.getString("genre"),
                            rs.getInt("rank_in_genre"),
                            rs.getInt("movie_id"),
                            rs.getString("title"),
                            (Integer) rs.getObject("release_year"),
                            rs.getBigDecimal("avg_rating"),
                            rs.getLong("total_ratings"),
                            rs.getBigDecimal("imdb_rating")
                    ));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao consultar top 10 filmes por gênero no Data Mart", e);
        }
    }
}
