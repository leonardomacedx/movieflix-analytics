package com.lmdp.movieflix.resource;

import com.lmdp.movieflix.resource.dto.MovieRequest;
import com.lmdp.movieflix.resource.dto.MovieResponse;
import com.lmdp.movieflix.service.MovieService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;
import java.util.List;

@Path("/api/movies")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Filmes", description = "Cadastro e avaliação de filmes")
public class MovieResource {

    private final MovieService movieService;

    @Inject
    public MovieResource(MovieService movieService) {
        this.movieService = movieService;
    }

    @GET
    @Operation(summary = "Lista todos os filmes")
    @APIResponse(responseCode = "200", description = "Filmes retornados com sucesso")
    public List<MovieResponse> findAll() {
        return movieService.findAll();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Busca um filme pelo ID")
    @APIResponse(responseCode = "200", description = "Filme encontrado")
    @APIResponse(responseCode = "404", description = "Filme não encontrado")
    public MovieResponse findById(@PathParam("id") Long id) {
        return movieService.findById(id);
    }

    @POST
    @Operation(summary = "Cadastra um filme")
    @APIResponse(responseCode = "201", description = "Filme cadastrado")
    @APIResponse(responseCode = "400", description = "Dados inválidos")
    public Response create(@Valid MovieRequest request, @Context UriInfo uriInfo) {
        MovieResponse created = movieService.create(request);
        URI location = uriInfo.getAbsolutePathBuilder()
                .path(created.id().toString())
                .build();

        return Response.created(location)
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Atualiza um filme")
    @APIResponse(responseCode = "200", description = "Filme atualizado")
    @APIResponse(responseCode = "400", description = "Dados inválidos")
    @APIResponse(responseCode = "404", description = "Filme não encontrado")
    public MovieResponse update(@PathParam("id") Long id, @Valid MovieRequest request) {
        return movieService.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Exclui um filme")
    @APIResponse(responseCode = "204", description = "Filme excluído")
    @APIResponse(responseCode = "404", description = "Filme não encontrado")
    public Response delete(@PathParam("id") Long id) {
        movieService.delete(id);
        return Response.noContent().build();
    }
}
