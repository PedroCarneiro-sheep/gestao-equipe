package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequest(
        @NotBlank(message = "senha atual e obrigatoria")
        String senhaAtual,

        @NotBlank(message = "nova senha e obrigatoria")
        @Size(min = 8, message = "senha deve ter no minimo 8 caracteres")
        String novaSenha
) {
}
