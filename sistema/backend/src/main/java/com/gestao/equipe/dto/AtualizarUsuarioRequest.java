package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Edicao de dados de um usuario. {@code ativo} permite ativar/desativar.
 */
public record AtualizarUsuarioRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        boolean ativo
) {
}
