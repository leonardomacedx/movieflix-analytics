package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;

public record GenrePerformanceResponse(
        String genre,
        long totalMovies,
        long totalRatings,
        BigDecimal avgRating
) {
}
