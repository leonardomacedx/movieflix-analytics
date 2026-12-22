package com.lmdp.movieflix.data.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CleanRating(
        int ratingId,
        int userId,
        int movieId,
        BigDecimal rating,
        OffsetDateTime watchedAt,
        String device
) {
}
