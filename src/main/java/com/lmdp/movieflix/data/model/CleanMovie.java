package com.lmdp.movieflix.data.model;

import java.math.BigDecimal;
import java.util.List;

public record CleanMovie(
        int movieId,
        String imdbId,
        String title,
        Integer releaseYear,
        String primaryGenre,
        List<String> genres,
        String director,
        Integer runtimeMinutes,
        String country,
        BigDecimal imdbRating
) {
}
