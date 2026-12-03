package com.lmdp.movieflix.resource.dto;

import com.lmdp.movieflix.domain.Movie;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MovieResponseTest {

    @Test
    void shouldMapMovieToResponse() {
        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("Interestelar");
        movie.setSynopsis("Uma equipe viaja por um buraco de minhoca.");
        movie.setGenre("Ficção científica");
        movie.setReleaseYear(2014);
        movie.setRating(9);

        MovieResponse response = MovieResponse.from(movie);

        assertEquals(1L, response.id());
        assertEquals("Interestelar", response.title());
        assertEquals("Uma equipe viaja por um buraco de minhoca.", response.synopsis());
        assertEquals("Ficção científica", response.genre());
        assertEquals(2014, response.releaseYear());
        assertEquals(9, response.rating());
    }

    @Test
    void shouldMapEmptyOptionalFieldsToNull() {
        Movie movie = new Movie();
        movie.setId(2L);
        movie.setTitle("Filme");
        movie.setRating(0);

        MovieResponse response = MovieResponse.from(movie);

        assertEquals(2L, response.id());
        assertEquals("Filme", response.title());
        assertNull(response.synopsis());
        assertNull(response.genre());
        assertNull(response.releaseYear());
        assertEquals(0, response.rating());
    }
}
