package com.lmdp.movieflix.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        String timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {

    public static ErrorResponse of(int status, String error, String message, String path, List<String> details) {
        return new ErrorResponse(
                Instant.now().toString(),
                status,
                error,
                message,
                path,
                details == null ? List.of() : List.copyOf(details)
        );
    }
}
