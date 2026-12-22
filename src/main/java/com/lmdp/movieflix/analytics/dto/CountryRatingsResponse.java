package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;

public record CountryRatingsResponse(
        String country,
        long totalRatings,
        long activeUsers,
        long distinctMoviesWatched,
        BigDecimal avgRating
) {
}
