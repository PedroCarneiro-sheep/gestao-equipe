package com.gestao.equipe.dto;

import com.gestao.equipe.enums.Prioridade;
import com.gestao.equipe.enums.Recorrencia;
import com.gestao.equipe.enums.StatusTarefa;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Tarefa enriquecida para a UI. {@code atrasada} e derivada (prazo < hoje e
 * status != CONCLUIDA). {@code historico} so vem preenchido no detalhe (GET /{id}).
 */
public record TarefaResponse(
        UUID id,
        String titulo,
        String descricao,
        UUID segmentoId,
        String segmentoNome,
        UUID equipeId,
        String equipeNome,
        UUID criadaPor,
        String criadaPorNome,
        Prioridade prioridade,
        StatusTarefa status,
        boolean atrasada,
        LocalDate prazo,
        Recorrencia recorrencia,
        String observacoes,
        List<Responsavel> responsaveis,
        List<HistoricoAprovacaoResponse> historico,
        Instant criadoEm,
        Instant atualizadoEm
) {
    public record Responsavel(UUID id, String nome) {
    }
}
