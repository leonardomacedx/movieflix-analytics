package com.lmdp.movieflix.data.etl;

import com.lmdp.movieflix.data.model.EtlReport;
import org.flywaydb.core.Flyway;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Entrypoint CLI para executar o ETL (Data Lake CSV -> PostgreSQL Data Warehouse).
 *
 * Variáveis de ambiente suportadas:
 * - DB_HOST (padrão: localhost)
 * - DB_PORT (padrão: 5433)
 * - DB_NAME (padrão: movieflix)
 * - DB_USER (padrão: movieflix)
 * - DB_PASSWORD (padrão: movieflix)
 * - JDBC_URL (opcional: sobrescreve DB_HOST/DB_PORT/DB_NAME)
 * - DATA_LAKE_DIR (padrão: data/lake)
 */
public class MovieFlixEtlMain {

    public static void main(String[] args) throws Exception {
        String dbHost = envOrDefault("DB_HOST", "localhost");
        String dbPort = envOrDefault("DB_PORT", "5433");
        String dbName = envOrDefault("DB_NAME", "movieflix");
        String dbUser = envOrDefault("DB_USER", "movieflix");
        String dbPassword = envOrDefault("DB_PASSWORD", "movieflix");
        String jdbcUrl = envOrDefault("JDBC_URL",
                "jdbc:postgresql://%s:%s/%s".formatted(dbHost, dbPort, dbName));
        Path dataLakeDir = Path.of(args.length > 0 ? args[0] : envOrDefault("DATA_LAKE_DIR", "data/lake"));

        System.out.println("=== MovieFlix Analytics - ETL (Data Lake -> Data Warehouse) ===");
        System.out.println("Data Lake : " + dataLakeDir.toAbsolutePath());
        System.out.println("PostgreSQL: " + jdbcUrl);

        // Garante que os schemas public, dw e dm existam mesmo se o ETL rodar antes da app Quarkus.
        Flyway.configure()
                .dataSource(jdbcUrl, dbUser, dbPassword)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        MovieFlixEtlService etlService = new MovieFlixEtlService();
        try (Connection connection = DriverManager.getConnection(jdbcUrl, dbUser, dbPassword)) {
            EtlReport report = etlService.run(dataLakeDir, connection);
            System.out.println("ETL concluído com sucesso!");
            System.out.printf(" - Filmes    : %d lidos -> %d carregados em dw.dim_movies%n",
                    report.moviesRead(), report.moviesLoaded());
            System.out.printf(" - Usuários  : %d lidos -> %d carregados em dw.dim_users%n",
                    report.usersRead(), report.usersLoaded());
            System.out.printf(" - Avaliações: %d lidas -> %d carregadas em dw.fact_ratings%n",
                    report.ratingsRead(), report.ratingsLoaded());
            System.out.printf(" - Rejeitados/duplicados descartados: %d%n", report.recordsRejected());
            System.out.printf(" - Tempo total: %d ms%n", report.durationMillis());
        }
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value.strip();
    }
}
