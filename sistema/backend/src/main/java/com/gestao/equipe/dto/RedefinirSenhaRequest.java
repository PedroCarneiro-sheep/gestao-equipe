package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RedefinirSenhaRequest(
        @NotBlank(message = "token e obrigatorio")
        String token,

        @NotBlank(message = "nova senha e obrigatoria")
        @Size(min = 8, message = "senha deve ter no minimo 8 caracteres")
        String novaSenha
) {
}
