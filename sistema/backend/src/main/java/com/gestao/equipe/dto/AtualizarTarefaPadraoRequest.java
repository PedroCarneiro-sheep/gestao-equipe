package com.gestao.equipe.dto;

import com.gestao.equipe.enums.Periodicidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AtualizarTarefaPadraoRequest(
        @NotBlank(message = "titulo e obrigatorio")
        String titulo,

        String descricao,

        Integer diaReferencia,

        @NotNull(message = "periodicidade e obrigatoria")
        Periodicidade periodicidade,

        boolean ativo
) {
}
