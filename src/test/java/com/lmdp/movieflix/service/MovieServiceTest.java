package com.lmdp.movieflix.service;

import com.lmdp.movieflix.exception.MovieNotFoundException;
import com.lmdp.movieflix.repository.MovieRepository;
import com.lmdp.movieflix.resource.dto.MovieRequest;
import com.lmdp.movieflix.resource.dto.MovieResponse;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@QuarkusTest
class MovieServiceTest {

    @Inject
    MovieService movieService;

    @Inject
    MovieRepository movieRepository;

    @BeforeEach
    void cleanDatabase() {
        QuarkusTransaction.requiringNew().run(() -> {
            movieRepository.deleteAll();
        });
    }

    @Test
    void shouldCreateMovieWithNormalizedTextFields() {
        MovieResponse created = movieService.create(new MovieRequest(
                "  Interestelar  ",
                "   ",
                "  Ficção científica  ",
                2014,
                9));

        assertNotNull(created.id());
        assertEquals("Interestelar", created.title());
        assertNull(created.synopsis());
        assertEquals("Ficção científica", created.genre());
        assertEquals(2014, created.releaseYear());
        assertEquals(9, created.rating());

        assertEquals(created, movieService.findById(created.id()));
    }

    @Test
    void shouldUpdateExistingMovie() {
        MovieResponse created = movieService.create(new MovieRequest("Duna", null, null, 2021, 8));

        MovieResponse updated = movieService.update(created.id(),
                new MovieRequest("Duna: Parte Dois", "Continuação", "Ficção científica", 2024, 10));

        assertEquals(created.id(), updated.id());
        assertEquals("Duna: Parte Dois", updated.title());
        assertEquals("Continuação", updated.synopsis());
        assertEquals("Ficção científica", updated.genre());
        assertEquals(2024, updated.releaseYear());
        assertEquals(10, updated.rating());
        assertEquals(updated, movieService.findById(created.id()));
    }

    @Test
    void shouldDeleteExistingMovie() {
        MovieResponse created = movieService.create(new MovieRequest("Matrix", null, null, 1999, 10));

        movieService.delete(created.id());

        assertThrows(MovieNotFoundException.class, () -> movieService.findById(created.id()));
    }

    @Test
    void shouldListMoviesOrderedByTitle() {
        movieService.create(new MovieRequest("Zumbi", null, null, null, 5));
        movieService.create(new MovieRequest("a origem", null, null, null, 9));
        movieService.create(new MovieRequest("Matrix", null, null, null, 10));

        List<String> titles = movieService.findAll().stream()
                .map(MovieResponse::title)
                .toList();


        assertEquals(List.of("a origem", "Matrix", "Zumbi"), titles);
    }

    @Test
    void shouldThrowWhenMovieDoesNotExist() {
        MovieRequest request = new MovieRequest("Filme", null, null, null, 5);

        assertThrows(MovieNotFoundException.class, () -> movieService.findById(999_999L));
        assertThrows(MovieNotFoundException.class, () -> movieService.update(999_999L, request));
        assertThrows(MovieNotFoundException.class, () -> movieService.delete(999_999L));
    }
}
