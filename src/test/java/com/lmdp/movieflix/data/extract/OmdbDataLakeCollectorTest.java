package com.lmdp.movieflix.data.extract;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OmdbDataLakeCollectorTest {

    @Test
    void shouldParseOmdbJsonAndFormatCsvLine() throws IOException {
        OmdbDataLakeCollector collector = new OmdbDataLakeCollector();
        String json = """
                {
                  "imdbID": "tt0816692",
                  "Title": "Interstellar",
                  "Year": "2014",
                  "Genre": "Adventure, Drama, Sci-Fi",
                  "Director": "Christopher Nolan",
                  "Runtime": "169 min",
                  "Country": "United States, United Kingdom",
                  "imdbRating": "8.7",
                  "Response": "True"
                }
                """;

        OmdbDataLakeCollector.OmdbMovieResponse movie = collector.parseResponse(json);

        assertTrue(movie.isSuccess());
        assertEquals("Interstellar", movie.title());

        String csvLine = OmdbDataLakeCollector.toCsvLine(4, movie);
        assertEquals(
                "4,tt0816692,Interstellar,2014,\"Adventure, Drama, Sci-Fi\",Christopher Nolan,169,\"United States, United Kingdom\",8.7",
                csvLine
        );
    }
}
