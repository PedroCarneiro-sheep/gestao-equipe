package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

public record AtualizarDepartamentoRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        boolean ativo
) {
}
