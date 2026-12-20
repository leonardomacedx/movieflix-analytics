package com.lmdp.movieflix.data.extract;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lmdp.movieflix.data.etl.CsvParser;

import java.io.BufferedWriter;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Coletor opcional de dados brutos via OMDb API (https://www.omdbapi.com/) para popular data/lake/movies.csv.
 *
 * Requer a variável de ambiente OMDB_API_KEY (chave gratuita obtida em https://www.omdbapi.com/apikey.aspx).
 * Caso não seja configurada, o repositório já fornece data/lake/movies.csv pronto para execução offline.
 */
public class OmdbDataLakeCollector {

    private static final String OMDB_BASE_URL = "https://www.omdbapi.com/";
    private static final String CSV_HEADER =
            "movie_id,imdb_id,title,release_year,genre,director,runtime_minutes,country,imdb_rating";

    static final List<String> DEFAULT_IMDB_IDS = List.of(
            "tt0111161", "tt0068646", "tt0468569", "tt0816692", "tt1375666", "tt0133093",
            "tt6751668", "tt0245429", "tt0317248", "tt0109830", "tt0110912", "tt0137523",
            "tt0120737", "tt0167260", "tt4154796", "tt1160419", "tt15239678", "tt15398776",
            "tt4633694", "tt2380307", "tt0910970", "tt0114709", "tt2096673", "tt0172495",
            "tt1392190", "tt0114369", "tt0102926", "tt1130884", "tt8946378", "tt2278388",
            "tt0829482", "tt1119646", "tt0861739", "tt0140888", "tt1856101", "tt6710474"
    );

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OmdbMovieResponse(
            @JsonProperty("imdbID") String imdbId,
            @JsonProperty("Title") String title,
            @JsonProperty("Year") String year,
            @JsonProperty("Genre") String genre,
            @JsonProperty("Director") String director,
            @JsonProperty("Runtime") String runtime,
            @JsonProperty("Country") String country,
            @JsonProperty("imdbRating") String imdbRating,
            @JsonProperty("Response") String response,
            @JsonProperty("Error") String error
    ) {
        public boolean isSuccess() {
            return "True".equalsIgnoreCase(response);
        }
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OmdbDataLakeCollector() {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                new ObjectMapper()
        );
    }

    public OmdbDataLakeCollector(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public static void main(String[] args) throws Exception {
        String apiKey = System.getenv("OMDB_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Variável OMDB_API_KEY não configurada.");
            System.err.println("Obtenha uma chave gratuita em https://www.omdbapi.com/apikey.aspx");
            System.err.println("Ou utilize os arquivos CSV já incluídos em data/lake/ para execução offline.");
            System.exit(1);
        }

        Path outputPath = Path.of(args.length > 0 ? args[0] : "data/lake/movies.csv");
        OmdbDataLakeCollector collector = new OmdbDataLakeCollector();
        int count = collector.collectToCsv(apiKey.strip(), DEFAULT_IMDB_IDS, outputPath);
        System.out.printf("Coleta concluída: %d filmes salvos em %s%n", count, outputPath.toAbsolutePath());
    }

    public int collectToCsv(String apiKey, List<String> imdbIds, Path outputPath)
            throws IOException, InterruptedException {
        List<String> lines = new ArrayList<>();
        int movieId = 1;

        for (String imdbId : imdbIds) {
            OmdbMovieResponse movie = fetchByImdbId(apiKey, imdbId);
            if (movie != null && movie.isSuccess()) {
                lines.add(toCsvLine(movieId++, movie));
            }
        }

        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write(CSV_HEADER);
            writer.newLine();
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
        return lines.size();
    }

    public OmdbMovieResponse fetchByImdbId(String apiKey, String imdbId) throws IOException, InterruptedException {
        String encodedKey = URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
        String encodedId = URLEncoder.encode(imdbId, StandardCharsets.UTF_8);
        URI uri = URI.create(OMDB_BASE_URL + "?apikey=" + encodedKey + "&i=" + encodedId);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("OMDb API retornou HTTP " + response.statusCode() + " para " + imdbId);
        }
        return parseResponse(response.body());
    }

    public OmdbMovieResponse parseResponse(String json) throws IOException {
        return objectMapper.readValue(json, OmdbMovieResponse.class);
    }

    public static String toCsvLine(int movieId, OmdbMovieResponse movie) {
        String runtimeDigits = extractDigits(movie.runtime());
        return String.join(",",
                String.valueOf(movieId),
                CsvParser.escapeField(nullToNA(movie.imdbId())),
                CsvParser.escapeField(nullToNA(movie.title())),
                CsvParser.escapeField(extractYear(movie.year())),
                CsvParser.escapeField(nullToNA(movie.genre())),
                CsvParser.escapeField(nullToNA(movie.director())),
                CsvParser.escapeField(runtimeDigits),
                CsvParser.escapeField(nullToNA(movie.country())),
                CsvParser.escapeField(nullToNA(movie.imdbRating()))
        );
    }

    private static String extractYear(String rawYear) {
        if (rawYear == null || rawYear.isBlank() || rawYear.equalsIgnoreCase("N/A")) {
            return "N/A";
        }
        String digits = rawYear.replaceAll("[^0-9]", "");
        return digits.length() >= 4 ? digits.substring(0, 4) : "N/A";
    }

    private static String extractDigits(String rawRuntime) {
        if (rawRuntime == null || rawRuntime.isBlank() || rawRuntime.equalsIgnoreCase("N/A")) {
            return "N/A";
        }
        String digits = rawRuntime.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? "N/A" : digits;
    }

    private static String nullToNA(String value) {
        return (value == null || value.isBlank()) ? "N/A" : value.strip();
    }
}
