package com.gestao.equipe.dto;

import com.gestao.equipe.entity.SegmentoServico;

import java.time.Instant;
import java.util.UUID;

public record SegmentoResponse(
        UUID id,
        String nome,
        String descricao,
        boolean ativo,
        Instant criadoEm
) {
    public static SegmentoResponse from(SegmentoServico s) {
        return new SegmentoResponse(s.getId(), s.getNome(), s.getDescricao(), s.isAtivo(), s.getCriadoEm());
    }
}
