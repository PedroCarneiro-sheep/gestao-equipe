package com.gestao.equipe.dto;

import com.gestao.equipe.entity.Organizacao;

import java.time.Instant;
import java.util.UUID;

public record OrganizacaoResponse(
        UUID id,
        String nome,
        String slug,
        String schemaName,
        String plano,
        boolean ativo,
        Instant criadoEm
) {
    public static OrganizacaoResponse from(Organizacao o) {
        return new OrganizacaoResponse(
                o.getId(), o.getNome(), o.getSlug(), o.getSchemaName(),
                o.getPlano(), o.isAtivo(), o.getCriadoEm());
    }
}
