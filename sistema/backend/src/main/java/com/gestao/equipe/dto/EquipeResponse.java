package com.gestao.equipe.dto;

import com.gestao.equipe.entity.Equipe;

import java.time.Instant;
import java.util.UUID;

/**
 * Equipe enriquecida com nomes (lider, gerente, departamento) e contagem de
 * membros para a UI nao precisar de joins no frontend.
 */
public record EquipeResponse(
        UUID id,
        String nome,
        UUID liderId,
        String liderNome,
        UUID gerenteId,
        String gerenteNome,
        UUID departamentoId,
        String departamentoNome,
        long qtdMembros,
        boolean ativo,
        Instant criadoEm
) {
    public static EquipeResponse from(Equipe e, String liderNome, String gerenteNome,
                                      String departamentoNome, long qtdMembros) {
        return new EquipeResponse(
                e.getId(), e.getNome(),
                e.getLiderId(), liderNome,
                e.getGerenteId(), gerenteNome,
                e.getDepartamentoId(), departamentoNome,
                qtdMembros, e.isAtivo(), e.getCriadoEm());
    }
}
