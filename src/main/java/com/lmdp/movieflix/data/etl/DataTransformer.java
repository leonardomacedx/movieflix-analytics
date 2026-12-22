package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.CleanMovie;
import com.lmdp.movieflix.data.model.CleanRating;
import com.lmdp.movieflix.data.model.CleanUser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Etapa Transform (T) do ETL: limpa strings, padroniza países/gêneros, calcula faixas etárias,
 * remove duplicatas e descarta registros inválidos ou órfãos.
 */
public class DataTransformer {

    private static final BigDecimal MIN_RATING = BigDecimal.ZERO;
    private static final BigDecimal MAX_RATING = BigDecimal.TEN;

    private static final Map<String, String> COUNTRY_ALIASES = Map.ofEntries(
            Map.entry("br", "Brazil"),
            Map.entry("brasil", "Brazil"),
            Map.entry("brazil", "Brazil"),
            Map.entry("us", "United States"),
            Map.entry("usa", "United States"),
            Map.entry("eua", "United States"),
            Map.entry("united states", "United States"),
            Map.entry("united states of america", "United States"),
            Map.entry("pt", "Portugal"),
            Map.entry("portugal", "Portugal"),
            Map.entry("uk", "United Kingdom"),
            Map.entry("gb", "United Kingdom"),
            Map.entry("reino unido", "United Kingdom"),
            Map.entry("united kingdom", "United Kingdom"),
            Map.entry("ar", "Argentina"),
            Map.entry("argentina", "Argentina"),
            Map.entry("mx", "Mexico"),
            Map.entry("mexico", "Mexico"),
            Map.entry("de", "Germany"),
            Map.entry("alemanha", "Germany"),
            Map.entry("germany", "Germany"),
            Map.entry("jp", "Japan"),
            Map.entry("japao", "Japan"),
            Map.entry("japan", "Japan"),
            Map.entry("ca", "Canada"),
            Map.entry("canada", "Canada"),
            Map.entry("fr", "France"),
            Map.entry("franca", "France"),
            Map.entry("france", "France"),
            Map.entry("south korea", "South Korea"),
            Map.entry("new zealand", "New Zealand"),
            Map.entry("australia", "Australia")
    );

    public record TransformResult<T>(List<T> validRecords, int rejectedCount) {
    }

    public record AgeGroup(String label, short sortOrder) {
    }

    public TransformResult<CleanMovie> transformMovies(List<Map<String, String>> rawRows) {
        Map<Integer, CleanMovie> deduplicated = new LinkedHashMap<>();
        int rejected = 0;

        for (Map<String, String> row : rawRows) {
            Integer movieId = parseInt(row.get("movie_id"));
            String title = cleanText(row.get("title"));
            List<String> genres = parseGenres(row.get("genre"));

            if (movieId == null || movieId <= 0 || title == null || genres.isEmpty()) {
                rejected++;
                continue;
            }
            if (deduplicated.containsKey(movieId)) {
                rejected++;
                continue;
            }

            String imdbId = cleanText(row.get("imdb_id"));
            Integer releaseYear = parseReleaseYear(row.get("release_year"));
            String director = cleanText(row.get("director"));
            Integer runtimeMinutes = parsePositiveInt(row.get("runtime_minutes"));
            String country = normalizeCountry(row.get("country"));
            BigDecimal imdbRating = parseRatingOrNull(row.get("imdb_rating"));

            CleanMovie clean = new CleanMovie(
                    movieId,
                    imdbId,
                    title,
                    releaseYear,
                    genres.getFirst(),
                    List.copyOf(genres),
                    director,
                    runtimeMinutes,
                    country,
                    imdbRating
            );
            deduplicated.put(movieId, clean);
        }

        return new TransformResult<>(new ArrayList<>(deduplicated.values()), rejected);
    }

    public TransformResult<CleanUser> transformUsers(List<Map<String, String>> rawRows) {
        Map<Integer, CleanUser> deduplicated = new LinkedHashMap<>();
        int rejected = 0;

        for (Map<String, String> row : rawRows) {
            Integer userId = parseInt(row.get("user_id"));
            String fullName = cleanText(row.get("full_name"));
            Integer age = parseInt(row.get("age"));
            String country = normalizeCountry(row.get("country"));

            if (userId == null || userId <= 0 || fullName == null || age == null || age < 10 || age > 120 || country == null) {
                rejected++;
                continue;
            }
            if (deduplicated.containsKey(userId)) {
                rejected++;
                continue;
            }

            String email = cleanText(row.get("email"));
            if (email != null) {
                email = email.toLowerCase(Locale.ROOT);
            }
            AgeGroup ageGroup = classifyAgeGroup(age);
            String plan = cleanText(row.get("subscription_plan"));
            LocalDate signupDate = parseLocalDate(row.get("signup_date"));

            CleanUser clean = new CleanUser(
                    userId,
                    fullName,
                    email,
                    age,
                    ageGroup.label(),
                    ageGroup.sortOrder(),
                    country,
                    plan,
                    signupDate
            );
            deduplicated.put(userId, clean);
        }

        return new TransformResult<>(new ArrayList<>(deduplicated.values()), rejected);
    }

    public TransformResult<CleanRating> transformRatings(
            List<Map<String, String>> rawRows,
            Set<Integer> validUserIds,
            Set<Integer> validMovieIds
    ) {
        Map<Integer, CleanRating> deduplicated = new LinkedHashMap<>();
        int rejected = 0;

        for (Map<String, String> row : rawRows) {
            Integer ratingId = parseInt(row.get("rating_id"));
            Integer userId = parseInt(row.get("user_id"));
            Integer movieId = parseInt(row.get("movie_id"));
            BigDecimal rating = parseRatingOrNull(row.get("rating"));
            OffsetDateTime watchedAt = parseOffsetDateTime(row.get("watched_at"));

            if (ratingId == null || ratingId <= 0
                    || userId == null || !validUserIds.contains(userId)
                    || movieId == null || !validMovieIds.contains(movieId)
                    || rating == null
                    || watchedAt == null) {
                rejected++;
                continue;
            }
            if (deduplicated.containsKey(ratingId)) {
                rejected++;
                continue;
            }

            String device = cleanText(row.get("device"));
            CleanRating clean = new CleanRating(ratingId, userId, movieId, rating, watchedAt, device);
            deduplicated.put(ratingId, clean);
        }

        return new TransformResult<>(new ArrayList<>(deduplicated.values()), rejected);
    }

    public static AgeGroup classifyAgeGroup(int age) {
        if (age < 18) {
            return new AgeGroup("< 18", (short) 1);
        }
        if (age <= 24) {
            return new AgeGroup("18-24", (short) 2);
        }
        if (age <= 34) {
            return new AgeGroup("25-34", (short) 3);
        }
        if (age <= 44) {
            return new AgeGroup("35-44", (short) 4);
        }
        if (age <= 54) {
            return new AgeGroup("45-54", (short) 5);
        }
        return new AgeGroup("55+", (short) 6);
    }

    public static String normalizeCountry(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        // Em retornos da OMDb podem vir vários países separados por vírgula; usa o primeiro como principal.
        String primary = cleaned.split(",")[0].strip();
        String key = stripAccents(primary).toLowerCase(Locale.ROOT);
        return COUNTRY_ALIASES.getOrDefault(key, primary);
    }

    public static List<String> parseGenres(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return List.of();
        }
        Set<String> genres = new LinkedHashSet<>();
        for (String part : cleaned.split(",")) {
            String genre = cleanText(part);
            if (genre != null) {
                genres.add(genre);
            }
        }
        return new ArrayList<>(genres);
    }

    public static String cleanText(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.strip();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("N/A") || trimmed.equalsIgnoreCase("null")) {
            return null;
        }
        return trimmed;
    }

    private static Integer parseInt(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        try {
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parsePositiveInt(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        // Aceita formatos como "142" ou "142 min" (padrão OMDb)
        String digits = cleaned.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(digits);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseReleaseYear(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        if (cleaned.length() >= 4) {
            String firstFour = cleaned.substring(0, 4);
            Integer year = parseInt(firstFour);
            if (year != null && year >= 1888 && year <= 2100) {
                return year;
            }
        }
        return null;
    }

    private static BigDecimal parseRatingOrNull(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        try {
            BigDecimal val = new BigDecimal(cleaned.replace(',', '.')).setScale(1, RoundingMode.HALF_UP);
            if (val.compareTo(MIN_RATING) < 0 || val.compareTo(MAX_RATING) > 0) {
                return null;
            }
            return val;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate parseLocalDate(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        try {
            return LocalDate.parse(cleaned);
        } catch (Exception e) {
            return null;
        }
    }

    private static OffsetDateTime parseOffsetDateTime(String raw) {
        String cleaned = cleanText(raw);
        if (cleaned == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(cleaned);
        } catch (Exception e) {
            return null;
        }
    }

    private static String stripAccents(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
