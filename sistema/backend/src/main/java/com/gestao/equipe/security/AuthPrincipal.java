package com.gestao.equipe.security;

import com.gestao.equipe.enums.NivelHierarquico;

import java.util.UUID;

/**
 * Principal autenticado, montado a partir das claims do JWT. Fica disponivel via
 * {@code SecurityContextHolder} e {@link CurrentUser}.
 */
public record AuthPrincipal(
        UUID usuarioId,
        String email,
        NivelHierarquico nivel,
        UUID organizacaoId,
        String schemaName,
        String slug
) {
}
