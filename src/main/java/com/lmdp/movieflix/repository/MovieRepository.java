package com.lmdp.movieflix.repository;

import com.lmdp.movieflix.domain.Movie;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class MovieRepository implements PanacheRepository<Movie> {

    public List<Movie> findAllOrderedByTitle() {
        return list("order by lower(title), title");
    }
}
