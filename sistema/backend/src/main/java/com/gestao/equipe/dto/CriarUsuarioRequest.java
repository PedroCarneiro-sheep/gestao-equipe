package com.gestao.equipe.dto;

import com.gestao.equipe.enums.NivelHierarquico;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Criacao de usuario por um superior na hierarquia. {@code equipeId} so se aplica
 * a MEMBRO e e opcional na Fase 2 (a alocacao em equipe vem na Fase 3).
 */
public record CriarUsuarioRequest(
        @NotBlank(message = "nome e obrigatorio")
        String nome,

        @NotBlank(message = "email e obrigatorio")
        @Email(message = "email invalido")
        String email,

        @NotBlank(message = "senha e obrigatoria")
        @Size(min = 8, message = "senha deve ter no minimo 8 caracteres")
        String senha,

        @NotNull(message = "nivel e obrigatorio")
        NivelHierarquico nivel,

        UUID equipeId
) {
}
