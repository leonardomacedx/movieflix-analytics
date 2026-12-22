package com.lmdp.movieflix.data.etl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvParserTest {

    @Test
    void shouldParseQuotedFieldsWithCommasAndEscapedQuotes() {
        List<String> fields = CsvParser.parseLine("1,\"Inception, \"\"Special\"\" Edition\",\"Action, Sci-Fi\",2010");

        assertEquals(List.of("1", "Inception, \"Special\" Edition", "Action, Sci-Fi", "2010"), fields);
    }

    @Test
    void shouldReadCsvWithHeaderSkippingBlankLines(@TempDir Path tempDir) throws IOException {
        Path csv = tempDir.resolve("sample.csv");
        Files.writeString(csv, """
                \uFEFFmovie_id,title,genre
                1,Interstellar,"Adventure, Drama, Sci-Fi"

                2,Parasite,"Drama, Thriller"
                """);

        List<Map<String, String>> rows = CsvParser.readWithHeader(csv);

        assertEquals(2, rows.size());
        assertEquals("1", rows.get(0).get("movie_id"));
        assertEquals("Interstellar", rows.get(0).get("title"));
        assertEquals("Adventure, Drama, Sci-Fi", rows.get(0).get("genre"));
        assertEquals("Parasite", rows.get(1).get("title"));
    }

    @Test
    void shouldEscapeFieldsContainingCommasOrQuotes() {
        assertEquals("Simple", CsvParser.escapeField("Simple"));
        assertEquals("\"Action, Sci-Fi\"", CsvParser.escapeField("Action, Sci-Fi"));
        assertEquals("\"He said \"\"Hi\"\"\"", CsvParser.escapeField("He said \"Hi\""));
    }
}
