package com.lmdp.movieflix.resource.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MovieRequest(

        @NotBlank(message = "O título é obrigatório")
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres")
        String title,

        @Size(max = 2000, message = "A sinopse deve ter no máximo 2000 caracteres")
        String synopsis,

        @Size(max = 80, message = "O gênero deve ter no máximo 80 caracteres")
        String genre,

        @Min(value = 1888, message = "O ano de lançamento deve ser maior ou igual a 1888")
        @Max(value = 2100, message = "O ano de lançamento deve ser menor ou igual a 2100")
        Integer releaseYear,

        @NotNull(message = "A nota é obrigatória")
        @Min(value = 0, message = "A nota deve ser maior ou igual a 0")
        @Max(value = 10, message = "A nota deve ser menor ou igual a 10")
        Integer rating
) {
}
