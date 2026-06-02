package com.gestao.equipe.dto;

import com.gestao.equipe.entity.TarefaPadrao;
import com.gestao.equipe.enums.Periodicidade;

import java.time.Instant;
import java.util.UUID;

public record TarefaPadraoResponse(
        UUID id,
        UUID segmentoId,
        String titulo,
        String descricao,
        Integer diaReferencia,
        Periodicidade periodicidade,
        boolean ativo,
        Instant criadoEm
) {
    public static TarefaPadraoResponse from(TarefaPadrao t) {
        return new TarefaPadraoResponse(
                t.getId(), t.getSegmentoId(), t.getTitulo(), t.getDescricao(),
                t.getDiaReferencia(), t.getPeriodicidade(), t.isAtivo(), t.getCriadoEm());
    }
}
