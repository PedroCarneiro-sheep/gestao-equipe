package com.gestao.equipe.dto;

import com.gestao.equipe.enums.Prioridade;
import com.gestao.equipe.enums.Recorrencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Edicao dos campos de uma tarefa (nao altera status nem responsaveis — estes
 * tem endpoints proprios). {@code segmentoId} pode ser trocado.
 */
public record AtualizarTarefaRequest(
        @NotBlank(message = "titulo e obrigatorio")
        String titulo,

        String descricao,

        @NotNull(message = "segmentoId e obrigatorio")
        UUID segmentoId,

        @NotNull(message = "prioridade e obrigatoria")
        Prioridade prioridade,

        @NotNull(message = "prazo e obrigatorio")
        LocalDate prazo,

        Recorrencia recorrencia,

        String observacoes
) {
}
