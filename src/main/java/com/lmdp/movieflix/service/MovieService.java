package com.lmdp.movieflix.service;

import com.lmdp.movieflix.domain.Movie;
import com.lmdp.movieflix.exception.MovieNotFoundException;
import com.lmdp.movieflix.repository.MovieRepository;
import com.lmdp.movieflix.resource.dto.MovieRequest;
import com.lmdp.movieflix.resource.dto.MovieResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
public class MovieService {

    private final MovieRepository movieRepository;

    @Inject
    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public List<MovieResponse> findAll() {
        return movieRepository.findAllOrderedByTitle().stream()
                .map(MovieResponse::from)
                .toList();
    }

    public MovieResponse findById(Long id) {
        return MovieResponse.from(findMovie(id));
    }

    @Transactional
    public MovieResponse create(MovieRequest request) {
        Movie movie = new Movie();
        applyRequest(movie, request);

        movieRepository.persist(movie);
        movieRepository.flush();

        return MovieResponse.from(movie);
    }

    @Transactional
    public MovieResponse update(Long id, MovieRequest request) {
        Movie movie = findMovie(id);
        applyRequest(movie, request);

        return MovieResponse.from(movie);
    }

    @Transactional
    public void delete(Long id) {
        Movie movie = findMovie(id);
        movieRepository.delete(movie);
    }

    private Movie findMovie(Long id) {
        return movieRepository.findByIdOptional(id)
                .orElseThrow(() -> new MovieNotFoundException(id));
    }

    private void applyRequest(Movie movie, MovieRequest request) {
        movie.setTitle(request.title().strip());
        movie.setSynopsis(trimToNull(request.synopsis()));
        movie.setGenre(trimToNull(request.genre()));
        movie.setReleaseYear(request.releaseYear());
        movie.setRating(request.rating());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
