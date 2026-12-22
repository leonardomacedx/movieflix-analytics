package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsSummaryResponse(
        long totalMovies,
        long totalUsers,
        long totalRatings,
        BigDecimal overallAvgRating,
        String topCountry,
        String bestGenre,
        List<String> availableGenres
) {
}
