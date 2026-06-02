package com.gestao.equipe.dto;

/**
 * Resposta do login. O token vai no cookie HttpOnly; aqui devolvemos so os dados
 * do usuario pro frontend popular o estado de sessao.
 */
public record LoginResponse(
        UsuarioResponse usuario,
        String slug
) {
}
