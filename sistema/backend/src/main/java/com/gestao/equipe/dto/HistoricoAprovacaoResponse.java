package com.gestao.equipe.dto;

import com.gestao.equipe.enums.AcaoAprovacao;

import java.time.Instant;
import java.util.UUID;

public record HistoricoAprovacaoResponse(
        UUID id,
        AcaoAprovacao acao,
        UUID atorId,
        String atorNome,
        String comentario,
        Instant criadoEm
) {
}
