package com.lmdp.movieflix.analytics.resource;

import com.lmdp.movieflix.analytics.dto.AgeGroupRatingResponse;
import com.lmdp.movieflix.analytics.dto.AnalyticsSummaryResponse;
import com.lmdp.movieflix.analytics.dto.CountryRatingsResponse;
import com.lmdp.movieflix.analytics.dto.GenrePerformanceResponse;
import com.lmdp.movieflix.analytics.dto.PopularMovieResponse;
import com.lmdp.movieflix.analytics.dto.TopMovieByGenreResponse;
import com.lmdp.movieflix.analytics.repository.AnalyticsRepository;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/api/analytics")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Analytics (Data Mart)", description = "Consultas analíticas sobre as visões do Data Mart (schema dm)")
public class AnalyticsResource {

    private final AnalyticsRepository analyticsRepository;

    @Inject
    public AnalyticsResource(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    @GET
    @Path("/summary")
    @Operation(summary = "Resumo executivo do Data Warehouse e Data Mart")
    @APIResponse(responseCode = "200", description = "KPIs principais retornados com sucesso")
    public AnalyticsSummaryResponse getSummary() {
        return analyticsRepository.findSummary();
    }

    @GET
    @Path("/popular-movies")
    @Operation(summary = "Lista os filmes mais populares (padrão: Top 5)")
    @APIResponse(responseCode = "200", description = "Ranking de popularidade retornado com sucesso")
    public List<PopularMovieResponse> getPopularMovies(
            @Parameter(description = "Quantidade máxima de filmes (entre 1 e 50)")
            @QueryParam("limit") @DefaultValue("5") int limit
    ) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return analyticsRepository.findPopularMovies(safeLimit);
    }

    @GET
    @Path("/genres")
    @Operation(summary = "Desempenho e avaliação média por gênero")
    @APIResponse(responseCode = "200", description = "Métricas por gênero retornadas com sucesso")
    public List<GenrePerformanceResponse> getGenrePerformance() {
        return analyticsRepository.findGenrePerformance();
    }

    @GET
    @Path("/countries")
    @Operation(summary = "Número de avaliações e usuários ativos por país")
    @APIResponse(responseCode = "200", description = "Métricas por país retornadas com sucesso")
    public List<CountryRatingsResponse> getRatingsByCountry() {
        return analyticsRepository.findRatingsByCountry();
    }

    @GET
    @Path("/age-groups")
    @Operation(summary = "Nota média e volume de avaliações por faixa etária")
    @APIResponse(responseCode = "200", description = "Métricas por faixa etária retornadas com sucesso")
    public List<AgeGroupRatingResponse> getRatingsByAgeGroup() {
        return analyticsRepository.findAvgRatingByAgeGroup();
    }

    @GET
    @Path("/top-movies-by-genre")
    @Operation(summary = "Top 10 filmes mais bem avaliados por gênero")
    @APIResponse(responseCode = "200", description = "Ranking por gênero retornado com sucesso")
    public List<TopMovieByGenreResponse> getTopMoviesByGenre(
            @Parameter(description = "Filtro opcional de gênero (ex.: Action, Drama, Sci-Fi)")
            @QueryParam("genre") String genre
    ) {
        return analyticsRepository.findTopMoviesByGenre(genre);
    }
}
