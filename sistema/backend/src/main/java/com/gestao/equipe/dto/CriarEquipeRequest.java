package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Criacao de equipe. {@code gerenteId} e obrigatorio quando quem cria e
 * ADMINISTRADOR; quando quem cria e GERENTE, o service forca o gerente da equipe
 * para o proprio criador (ignorando este campo).
 */
public record CriarEquipeRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        @NotNull(message = "liderId e obrigatorio")
        UUID liderId,

        UUID gerenteId,

        UUID departamentoId
) {
}
