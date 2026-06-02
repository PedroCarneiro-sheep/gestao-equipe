package com.gestao.equipe.dto;

import com.gestao.equipe.entity.Departamento;

import java.time.Instant;
import java.util.UUID;

public record DepartamentoResponse(
        UUID id,
        String nome,
        boolean ativo,
        Instant criadoEm
) {
    public static DepartamentoResponse from(Departamento d) {
        return new DepartamentoResponse(d.getId(), d.getNome(), d.isAtivo(), d.getCriadoEm());
    }
}
