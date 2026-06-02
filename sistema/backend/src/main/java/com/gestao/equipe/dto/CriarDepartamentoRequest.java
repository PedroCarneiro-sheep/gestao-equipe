package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

public record CriarDepartamentoRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome
) {
}
