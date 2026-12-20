package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.EtlReport;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class MovieFlixEtlAndAnalyticsIntegrationTest {

    private static final Path DATA_LAKE_DIR = Path.of("data/lake");

    @Inject
    DataSource dataSource;

    @BeforeEach
    void cleanDataWarehouse() throws Exception {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    TRUNCATE TABLE
                        dw.fact_ratings,
                        dw.bridge_movie_genres,
                        dw.dim_genres,
                        dw.dim_movies,
                        dw.dim_users,
                        dw.etl_runs
                    RESTART IDENTITY CASCADE
                    """);
        }
    }

    @Test
    void shouldRunIdempotentEtlPopulateDataMartViewsAndServeAnalyticsEndpoints() throws Exception {
        MovieFlixEtlService etlService = new MovieFlixEtlService();

        EtlReport firstRun;
        EtlReport secondRun;
        try (Connection conn = dataSource.getConnection()) {
            firstRun = etlService.run(DATA_LAKE_DIR, conn);
            secondRun = etlService.run(DATA_LAKE_DIR, conn);

            // Valida contagens carregadas e rejeitadas no dataset versionado
            assertEquals(36, firstRun.moviesLoaded());
            assertEquals(120, firstRun.usersLoaded());
            assertTrue(firstRun.ratingsLoaded() > 600);
            assertEquals(10, firstRun.recordsRejected());

            // Valida idempotência (segunda carga mantém exatamente as mesmas quantidades no DW)
            assertEquals(firstRun.moviesLoaded(), secondRun.moviesLoaded());
            assertEquals(firstRun.usersLoaded(), secondRun.usersLoaded());
            assertEquals(firstRun.ratingsLoaded(), secondRun.ratingsLoaded());

            assertEquals(36, countRows(conn, "SELECT COUNT(*) FROM dw.dim_movies"));
            assertEquals(120, countRows(conn, "SELECT COUNT(*) FROM dw.dim_users"));
            assertEquals(firstRun.ratingsLoaded(), countRows(conn, "SELECT COUNT(*) FROM dw.fact_ratings"));
            assertEquals(2, countRows(conn, "SELECT COUNT(*) FROM dw.etl_runs"));
        }

        // 1. Summary
        given()
                .when()
                .get("/api/analytics/summary")
                .then()
                .statusCode(200)
                .body("totalMovies", equalTo(36))
                .body("totalUsers", equalTo(120))
                .body("totalRatings", equalTo(firstRun.ratingsLoaded()))
                .body("overallAvgRating", notNullValue())
                .body("topCountry", equalTo("Brazil"))
                .body("bestGenre", notNullValue())
                .body("availableGenres", hasSize(greaterThan(5)));

        // 2. Top 5 filmes mais populares
        given()
                .when()
                .get("/api/analytics/popular-movies?limit=5")
                .then()
                .statusCode(200)
                .body("$", hasSize(5))
                .body("[0].totalRatings", greaterThan(0));

        // 3. Melhor gênero por avaliação média
        given()
                .when()
                .get("/api/analytics/genres")
                .then()
                .statusCode(200)
                .body("$", hasSize(greaterThan(5)))
                .body("[0].avgRating", notNullValue());

        // 4. Número de avaliações por país
        given()
                .when()
                .get("/api/analytics/countries")
                .then()
                .statusCode(200)
                .body("$", hasSize(10))
                .body("[0].country", equalTo("Brazil"));

        // 5. Nota média por faixa etária (6 faixas ordenadas)
        given()
                .when()
                .get("/api/analytics/age-groups")
                .then()
                .statusCode(200)
                .body("$", hasSize(6))
                .body("[0].ageGroup", equalTo("< 18"))
                .body("[5].ageGroup", equalTo("55+"));

        // 6. Top 10 filmes por gênero filtrado
        given()
                .when()
                .get("/api/analytics/top-movies-by-genre?genre=Drama")
                .then()
                .statusCode(200)
                .body("$", hasSize(lessThanOrEqualTo(10)))
                .body("[0].genre", equalTo("Drama"))
                .body("[0].rankInGenre", equalTo(1));

        // 7. Dashboard HTML estático servido pelo Quarkus
        given()
                .when()
                .get("/analytics.html")
                .then()
                .statusCode(200)
                .body(containsString("MovieFlix Analytics"))
                .body(containsString("/api/analytics/summary"));
    }

    private static int countRows(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
