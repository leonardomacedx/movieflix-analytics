package com.lmdp.movieflix.analytics.dto;

import java.math.BigDecimal;

public record AgeGroupRatingResponse(
        String ageGroup,
        short ageGroupOrder,
        long totalUsers,
        long totalRatings,
        BigDecimal avgRating,
        BigDecimal minRating,
        BigDecimal maxRating
) {
}
