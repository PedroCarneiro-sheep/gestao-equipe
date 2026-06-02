package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

public record AtualizarSegmentoRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        String descricao,

        boolean ativo
) {
}
