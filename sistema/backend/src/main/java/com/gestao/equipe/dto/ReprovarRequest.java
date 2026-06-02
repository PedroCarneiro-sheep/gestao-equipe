package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Reprovacao de tarefa. Comentario obrigatorio (RN-03.2).
 */
public record ReprovarRequest(
        @NotBlank(message = "comentario e obrigatorio ao reprovar")
        String comentario
) {
}
