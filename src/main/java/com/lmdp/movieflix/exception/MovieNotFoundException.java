package com.lmdp.movieflix.exception;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(Long id) {
        super("Filme não encontrado: " + id);
    }
}
