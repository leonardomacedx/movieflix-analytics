package com.lmdp.movieflix.resource;

import com.lmdp.movieflix.repository.MovieRepository;
import com.lmdp.movieflix.resource.dto.MovieResponse;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@QuarkusTest
class MovieResourceTest {

    private static final String BASE_PATH = "/api/movies";

    @Inject
    MovieRepository movieRepository;

    @BeforeEach
    void cleanDatabase() {
        QuarkusTransaction.requiringNew().run(() -> {
            movieRepository.deleteAll();
        });
    }

    @Test
    void shouldCreateMovie() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "title": "Interestelar",
                          "synopsis": "Uma equipe viaja por um buraco de minhoca.",
                          "genre": "Ficção científica",
                          "releaseYear": 2014,
                          "rating": 9
                        }
                        """)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .header("Location", containsString(BASE_PATH + "/"))
                .body("id", notNullValue())
                .body("title", equalTo("Interestelar"))
                .body("synopsis", equalTo("Uma equipe viaja por um buraco de minhoca."))
                .body("genre", equalTo("Ficção científica"))
                .body("releaseYear", equalTo(2014))
                .body("rating", equalTo(9));
    }

    @Test
    void shouldListMoviesOrderedByTitleIgnoringCase() {
        createMovie("Zumbi", 5);
        createMovie("a origem", 9);
        createMovie("Matrix", 10);

        given()
                .when()
                .get(BASE_PATH)
                .then()
                .statusCode(200)
                .body("$", hasSize(3))
                .body("title", contains("a origem", "Matrix", "Zumbi"));
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoMovies() {
        given()
                .when()
                .get(BASE_PATH)
                .then()
                .statusCode(200)
                .body("$", hasSize(0));
    }

    @Test
    void shouldFindMovieById() {
        long id = createMovie("Duna", 8);

        MovieResponse movie = given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .extract()
                .as(MovieResponse.class);

        assertEquals(id, movie.id());
        assertEquals("Duna", movie.title());
        assertEquals(8, movie.rating());
    }

    @Test
    void shouldUpdateMovie() {
        long id = createMovie("Duna", 8);

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "title": "Duna: Parte Dois",
                          "synopsis": "Paul Atreides se une aos Fremen.",
                          "genre": "Ficção científica",
                          "releaseYear": 2024,
                          "rating": 10
                        }
                        """)
                .when()
                .put(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("id", equalTo(Math.toIntExact(id)))
                .body("title", equalTo("Duna: Parte Dois"))
                .body("synopsis", equalTo("Paul Atreides se une aos Fremen."))
                .body("genre", equalTo("Ficção científica"))
                .body("releaseYear", equalTo(2024))
                .body("rating", equalTo(10));

        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("title", equalTo("Duna: Parte Dois"))
                .body("rating", equalTo(10));
    }

    @Test
    void shouldDeleteMovie() {
        long id = createMovie("Matrix", 10);

        given()
                .when()
                .delete(BASE_PATH + "/" + id)
                .then()
                .statusCode(204);

        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("message", containsString("Filme não encontrado"));
    }

    @Test
    void shouldReturnNotFoundForMissingMovieOnAllOperations() {
        long missingId = 999_999L;

        given().when().get(BASE_PATH + "/" + missingId).then().statusCode(404);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("title", "Filme", "rating", 5))
                .when()
                .put(BASE_PATH + "/" + missingId)
                .then()
                .statusCode(404);
        given().when().delete(BASE_PATH + "/" + missingId).then().statusCode(404);
    }

    @Test
    void shouldTrimTextFieldsAndConvertBlankValuesToNull() {
        MovieResponse created = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "title", "  Interestelar  ",
                        "synopsis", "   ",
                        "genre", "  Ficção científica  ",
                        "rating", 9))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .body("synopsis", nullValue())
                .extract()
                .as(MovieResponse.class);

        assertNotNull(created.id());
        assertEquals("Interestelar", created.title());
        assertNull(created.synopsis());
        assertEquals("Ficção científica", created.genre());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldRejectInvalidRequests(String scenario, Map<String, Object> payload, String expectedDetail) {
        given()
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("error", equalTo("Bad Request"))
                .body("message", equalTo("Erro de validação nos dados enviados"))
                .body("details", hasItem(containsString(expectedDetail)));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                arguments("nota ausente", payload("Matrix", null, null), "A nota é obrigatória"),
                arguments("nota abaixo do mínimo", payload("Matrix", -1, null), "A nota deve ser maior ou igual a 0"),
                arguments("nota acima do máximo", payload("Matrix", 11, null), "A nota deve ser menor ou igual a 10"),
                arguments("título em branco", payload("   ", 10, null), "O título é obrigatório"),
                arguments("título muito longo", payload("x".repeat(256), 10, null), "O título deve ter no máximo 255 caracteres"),
                arguments("ano abaixo do mínimo", payload("Matrix", 10, 1887), "O ano de lançamento deve ser maior ou igual a 1888"),
                arguments("ano acima do máximo", payload("Matrix", 10, 2101), "O ano de lançamento deve ser menor ou igual a 2100"));
    }

    private long createMovie(String title, int rating) {
        Number id = given()
                .contentType(ContentType.JSON)
                .body(Map.of("title", title, "rating", rating))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .extract()
                .path("id");

        return id.longValue();
    }

    private static Map<String, Object> payload(String title, Integer rating, Integer releaseYear) {
        Map<String, Object> payload = new HashMap<>();
        if (title != null) {
            payload.put("title", title);
        }
        if (rating != null) {
            payload.put("rating", rating);
        }
        if (releaseYear != null) {
            payload.put("releaseYear", releaseYear);
        }
        return payload;
    }
}
