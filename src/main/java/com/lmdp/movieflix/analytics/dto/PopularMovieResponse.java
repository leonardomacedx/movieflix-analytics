package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;

public record PopularMovieResponse(
        int movieId,
        String title,
        String primaryGenre,
        Integer releaseYear,
        long totalRatings,
        long distinctUsers,
        BigDecimal avgRating,
        BigDecimal imdbRating
) {
}
