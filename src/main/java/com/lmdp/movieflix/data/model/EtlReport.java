package com.lmdp.movieflix.data.model;

import java.time.Duration;
import java.time.Instant;

public record EtlReport(
        Instant startedAt,
        Instant finishedAt,
        int moviesRead,
        int moviesLoaded,
        int usersRead,
        int usersLoaded,
        int ratingsRead,
        int ratingsLoaded,
        int recordsRejected
) {
    public long durationMillis() {
        return Duration.between(startedAt, finishedAt).toMillis();
    }
}
