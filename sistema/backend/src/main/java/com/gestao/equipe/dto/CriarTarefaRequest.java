package com.gestao.equipe.dto;

import com.gestao.equipe.enums.Prioridade;
import com.gestao.equipe.enums.Recorrencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Criacao de tarefa. {@code responsavelIds} so e aceito de LIDER/ADMIN (gerente
 * cria demanda macro sem responsaveis). {@code recorrencia} default UNICA.
 */
public record CriarTarefaRequest(
        @NotBlank(message = "titulo e obrigatorio")
        String titulo,

        String descricao,

        @NotNull(message = "segmentoId e obrigatorio")
        UUID segmentoId,

        @NotNull(message = "equipeId e obrigatorio")
        UUID equipeId,

        @NotNull(message = "prioridade e obrigatoria")
        Prioridade prioridade,

        @NotNull(message = "prazo e obrigatorio")
        LocalDate prazo,

        Recorrencia recorrencia,

        String observacoes,

        List<UUID> responsavelIds
) {
}
