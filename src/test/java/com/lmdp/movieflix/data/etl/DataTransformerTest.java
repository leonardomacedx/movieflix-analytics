package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.CleanMovie;
import com.lmdp.movieflix.data.model.CleanRating;
import com.lmdp.movieflix.data.model.CleanUser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DataTransformerTest {

    private final DataTransformer transformer = new DataTransformer();

    @Test
    void shouldCleanNormalizeDeduplicateAndRejectInvalidMovies() {
        List<Map<String, String>> rawMovies = List.of(
                Map.of(
                        "movie_id", "1",
                        "imdb_id", "tt0816692",
                        "title", "  Interstellar  ",
                        "release_year", "2014",
                        "genre", "Adventure, Drama, Sci-Fi",
                        "director", "N/A",
                        "runtime_minutes", "169 min",
                        "country", "USA, UK",
                        "imdb_rating", "8.7"
                ),
                // Duplicata do movie_id 1 -> rejeitada
                Map.of(
                        "movie_id", "1",
                        "imdb_id", "tt0816692",
                        "title", "Interstellar",
                        "release_year", "2014",
                        "genre", "Sci-Fi",
                        "director", "Christopher Nolan",
                        "runtime_minutes", "169",
                        "country", "USA",
                        "imdb_rating", "8.7"
                ),
                // Título em branco -> rejeitada
                Map.of(
                        "movie_id", "2",
                        "imdb_id", "tt0000001",
                        "title", "   ",
                        "release_year", "2020",
                        "genre", "Drama",
                        "director", "Someone",
                        "runtime_minutes", "100",
                        "country", "Brazil",
                        "imdb_rating", "7.0"
                )
        );

        var result = transformer.transformMovies(rawMovies);

        assertEquals(1, result.validRecords().size());
        assertEquals(2, result.rejectedCount());

        CleanMovie movie = result.validRecords().getFirst();
        assertEquals("Interstellar", movie.title());
        assertEquals("Adventure", movie.primaryGenre());
        assertEquals(List.of("Adventure", "Drama", "Sci-Fi"), movie.genres());
        assertNull(movie.director());
        assertEquals(169, movie.runtimeMinutes());
        assertEquals("United States", movie.country());
        assertEquals(new BigDecimal("8.7"), movie.imdbRating());
    }

    @Test
    void shouldNormalizeCountriesClassifyAgeGroupsAndRejectInvalidUsers() {
        List<Map<String, String>> rawUsers = List.of(
                Map.of(
                        "user_id", "1",
                        "full_name", "  Ana Silva  ",
                        "email", "ANA@MOVIEFLIX.EXAMPLE",
                        "age", "29",
                        "country", "  brasil ",
                        "subscription_plan", "Premium",
                        "signup_date", "2024-05-10"
                ),
                Map.of(
                        "user_id", "2",
                        "full_name", "Child User",
                        "email", "child@movieflix.example",
                        "age", "6",
                        "country", "BR",
                        "subscription_plan", "Basic",
                        "signup_date", "2024-05-11"
                ),
                Map.of(
                        "user_id", "1",
                        "full_name", "Duplicate Ana",
                        "email", "ana2@movieflix.example",
                        "age", "29",
                        "country", "BR",
                        "subscription_plan", "Basic",
                        "signup_date", "2024-05-12"
                )
        );

        var result = transformer.transformUsers(rawUsers);

        assertEquals(1, result.validRecords().size());
        assertEquals(2, result.rejectedCount());

        CleanUser user = result.validRecords().getFirst();
        assertEquals("Ana Silva", user.fullName());
        assertEquals("ana@movieflix.example", user.email());
        assertEquals("25-34", user.ageGroup());
        assertEquals((short) 3, user.ageGroupOrder());
        assertEquals("Brazil", user.country());
    }

    @Test
    void shouldRejectOutOfRangeOrOrphanRatings() {
        List<Map<String, String>> rawRatings = List.of(
                Map.of("rating_id", "1", "user_id", "10", "movie_id", "100", "rating", "9.5", "watched_at", "2025-05-01T20:00:00Z", "device", "Smart TV"),
                Map.of("rating_id", "2", "user_id", "10", "movie_id", "100", "rating", "11.0", "watched_at", "2025-05-01T20:00:00Z", "device", "Web"),
                Map.of("rating_id", "3", "user_id", "999", "movie_id", "100", "rating", "8.0", "watched_at", "2025-05-01T20:00:00Z", "device", "Mobile"),
                Map.of("rating_id", "4", "user_id", "10", "movie_id", "999", "rating", "8.0", "watched_at", "2025-05-01T20:00:00Z", "device", "Tablet")
        );

        var result = transformer.transformRatings(rawRatings, Set.of(10), Set.of(100));

        assertEquals(1, result.validRecords().size());
        assertEquals(3, result.rejectedCount());

        CleanRating rating = result.validRecords().getFirst();
        assertEquals(new BigDecimal("9.5"), rating.rating());
        assertEquals("Smart TV", rating.device());
    }
}
