package com.lmdp.movieflix.resource.dto;

import com.lmdp.movieflix.domain.Movie;

public record MovieResponse(
        Long id,
        String title,
        String synopsis,
        String genre,
        Integer releaseYear,
        Integer rating
) {

    public static MovieResponse from(Movie movie) {
        return new MovieResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getSynopsis(),
                movie.getGenre(),
                movie.getReleaseYear(),
                movie.getRating()
        );
    }
}
