package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

public record CriarSegmentoRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        String descricao
) {
}
