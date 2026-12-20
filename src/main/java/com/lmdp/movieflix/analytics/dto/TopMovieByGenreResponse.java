package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;

public record TopMovieByGenreResponse(
        String genre,
        int rankInGenre,
        int movieId,
        String title,
        Integer releaseYear,
        BigDecimal avgRating,
        long totalRatings,
        BigDecimal imdbRating
) {
}
