package com.lmdp.movieflix.resource.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MovieRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidRequest() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldRejectInvalidRequest(String scenario, MovieRequest request, String field, String message) {
        Set<ConstraintViolation<MovieRequest>> violations = validator.validate(request);

        assertTrue(violations.stream().anyMatch(violation ->
                        violation.getPropertyPath().toString().equals(field)
                                && violation.getMessage().equals(message)),
                () -> "Esperava a violação '" + field + ": " + message + "', mas foram encontradas: " + violations);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                arguments("título nulo",
                        new MovieRequest(null, null, null, 2014, 9),
                        "title", "O título é obrigatório"),
                arguments("título em branco",
                        new MovieRequest("   ", null, null, 2014, 9),
                        "title", "O título é obrigatório"),
                arguments("título muito longo",
                        new MovieRequest("x".repeat(256), null, null, 2014, 9),
                        "title", "O título deve ter no máximo 255 caracteres"),
                arguments("sinopse muito longa",
                        new MovieRequest("Filme", "x".repeat(2001), null, 2014, 9),
                        "synopsis", "A sinopse deve ter no máximo 2000 caracteres"),
                arguments("gênero muito longo",
                        new MovieRequest("Filme", null, "x".repeat(81), 2014, 9),
                        "genre", "O gênero deve ter no máximo 80 caracteres"),
                arguments("ano abaixo do mínimo",
                        new MovieRequest("Filme", null, null, 1887, 9),
                        "releaseYear", "O ano de lançamento deve ser maior ou igual a 1888"),
                arguments("ano acima do máximo",
                        new MovieRequest("Filme", null, null, 2101, 9),
                        "releaseYear", "O ano de lançamento deve ser menor ou igual a 2100"),
                arguments("nota nula",
                        new MovieRequest("Filme", null, null, 2014, null),
                        "rating", "A nota é obrigatória"),
                arguments("nota abaixo do mínimo",
                        new MovieRequest("Filme", null, null, 2014, -1),
                        "rating", "A nota deve ser maior ou igual a 0"),
                arguments("nota acima do máximo",
                        new MovieRequest("Filme", null, null, 2014, 11),
                        "rating", "A nota deve ser menor ou igual a 10"));
    }

    private static MovieRequest validRequest() {
        return new MovieRequest(
                "Interestelar",
                "Uma equipe viaja por um buraco de minhoca.",
                "Ficção científica",
                2014,
                9);
    }
}
