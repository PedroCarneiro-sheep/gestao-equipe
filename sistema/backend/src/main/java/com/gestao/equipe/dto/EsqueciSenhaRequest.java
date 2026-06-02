package com.gestao.equipe.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EsqueciSenhaRequest(
        @NotBlank(message = "email e obrigatorio")
        @Email(message = "email invalido")
        String email
) {
}
