package com.gestao.equipe.dto;

import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.NivelHierarquico;

import java.time.Instant;
import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        String nome,
        String email,
        NivelHierarquico nivel,
        UUID equipeId,
        boolean ativo,
        Instant criadoEm
) {
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(
                u.getId(), u.getNome(), u.getEmail(), u.getNivel(),
                u.getEquipeId(), u.isAtivo(), u.getCriadoEm());
    }
}
