package com.gestao.equipe.dto;

import com.gestao.equipe.enums.Periodicidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CriarTarefaPadraoRequest(
        @NotNull(message = "segmentoId e obrigatorio")
        UUID segmentoId,

        @NotBlank(message = "titulo e obrigatorio")
        String titulo,

        String descricao,

        /** Mensal: 1-31; Anual: 1-365; Sob demanda: nulo. Validado no service. */
        Integer diaReferencia,

        @NotNull(message = "periodicidade e obrigatoria")
        Periodicidade periodicidade
) {
}
