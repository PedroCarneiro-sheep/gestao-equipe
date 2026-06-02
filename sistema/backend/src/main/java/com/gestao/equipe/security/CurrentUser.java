package com.gestao.equipe.security;

import com.gestao.equipe.enums.NivelHierarquico;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Atalho pra ler o usuario autenticado (o {@link AuthPrincipal} montado pelo
 * {@link JwtCookieAuthFilter}) de dentro de services e controllers.
 */
@Component
public class CurrentUser {

    public AuthPrincipal get() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthPrincipal principal)) {
            throw new IllegalStateException("Nenhum usuario autenticado no contexto");
        }
        return principal;
    }

    public UUID id() {
        return get().usuarioId();
    }

    public NivelHierarquico nivel() {
        return get().nivel();
    }

    public UUID organizacaoId() {
        return get().organizacaoId();
    }
}
