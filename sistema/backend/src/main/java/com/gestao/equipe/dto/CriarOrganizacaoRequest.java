package com.gestao.equipe.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payload de onboarding de uma nova organizacao. Cria a org + o primeiro
 * Administrador dela.
 */
public record CriarOrganizacaoRequest(

        @NotBlank(message = "nome e obrigatorio")
        String nome,

        @NotBlank(message = "slug e obrigatorio")
        @Pattern(
                regexp = "^[a-z0-9][a-z0-9-]{1,62}$",
                message = "slug deve ter 2-63 caracteres: minusculas, numeros e hifen, comecando por letra/numero")
        String slug,

        @NotBlank(message = "nome do administrador e obrigatorio")
        String adminNome,

        @NotBlank(message = "email do administrador e obrigatorio")
        @Email(message = "email do administrador invalido")
        String adminEmail,

        @NotBlank(message = "senha do administrador e obrigatoria")
        @Size(min = 8, message = "senha deve ter no minimo 8 caracteres")
        String adminSenha
) {
}
