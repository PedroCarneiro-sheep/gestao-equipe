package com.gestao.equipe.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Substitui o conjunto de responsaveis de uma tarefa (lista vazia = sem
 * responsaveis). Todos devem ser MEMBRO da equipe da tarefa.
 */
public record AtribuirResponsaveisRequest(
        @NotNull(message = "responsavelIds e obrigatorio (use lista vazia para limpar)")
        List<UUID> responsavelIds
) {
}
