package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AtualizarEquipeRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        @NotNull(message = "liderId e obrigatorio")
        UUID liderId,

        @NotNull(message = "gerenteId e obrigatorio")
        UUID gerenteId,

        UUID departamentoId,

        boolean ativo
) {
}
