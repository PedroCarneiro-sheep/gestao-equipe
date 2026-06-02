package com.gestao.equipe.dto;

import java.util.UUID;

/**
 * Aloca um MEMBRO em uma equipe, ou o remove da equipe atual quando
 * {@code equipeId} e nulo.
 */
public record AlocarMembroRequest(
        UUID equipeId
) {
}
