package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.CleanMovie;
import com.lmdp.movieflix.data.model.CleanRating;
import com.lmdp.movieflix.data.model.CleanUser;
import com.lmdp.movieflix.data.model.EtlReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Orquestra o pipeline completo Extract (CSV) -> Transform -> Load (PostgreSQL DW).
 */
public class MovieFlixEtlService {

    private final DataTransformer transformer;
    private final DataWarehouseLoader loader;

    public MovieFlixEtlService() {
        this(new DataTransformer(), new DataWarehouseLoader());
    }

    public MovieFlixEtlService(DataTransformer transformer, DataWarehouseLoader loader) {
        this.transformer = transformer;
        this.loader = loader;
    }

    public EtlReport run(Path dataLakeDir, Connection connection) throws IOException, SQLException {
        Instant startedAt = Instant.now();

        Path moviesPath = requireFile(dataLakeDir.resolve("movies.csv"));
        Path usersPath = requireFile(dataLakeDir.resolve("users.csv"));
        Path ratingsPath = requireFile(dataLakeDir.resolve("ratings.csv"));

        // 1. Extract (leitura dos arquivos brutos do Data Lake)
        List<Map<String, String>> rawMovies = CsvParser.readWithHeader(moviesPath);
        List<Map<String, String>> rawUsers = CsvParser.readWithHeader(usersPath);
        List<Map<String, String>> rawRatings = CsvParser.readWithHeader(ratingsPath);

        // 2. Transform (limpeza, normalização, validação e deduplicação)
        DataTransformer.TransformResult<CleanMovie> moviesResult = transformer.transformMovies(rawMovies);
        DataTransformer.TransformResult<CleanUser> usersResult = transformer.transformUsers(rawUsers);

        Set<Integer> validMovieIds = moviesResult.validRecords().stream()
                .map(CleanMovie::movieId)
                .collect(Collectors.toSet());
        Set<Integer> validUserIds = usersResult.validRecords().stream()
                .map(CleanUser::userId)
                .collect(Collectors.toSet());

        DataTransformer.TransformResult<CleanRating> ratingsResult =
                transformer.transformRatings(rawRatings, validUserIds, validMovieIds);

        int totalRejected = moviesResult.rejectedCount()
                + usersResult.rejectedCount()
                + ratingsResult.rejectedCount();

        Instant finishedAt = Instant.now();
        EtlReport report = new EtlReport(
                startedAt,
                finishedAt,
                rawMovies.size(),
                moviesResult.validRecords().size(),
                rawUsers.size(),
                usersResult.validRecords().size(),
                rawRatings.size(),
                ratingsResult.validRecords().size(),
                totalRejected
        );

        // 3. Load (carga transacional e idempotente no schema dw)
        loader.loadAll(
                connection,
                moviesResult.validRecords(),
                usersResult.validRecords(),
                ratingsResult.validRecords(),
                report
        );

        return report;
    }

    private static Path requireFile(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Arquivo do Data Lake não encontrado: " + path.toAbsolutePath());
        }
        return path;
    }
}
