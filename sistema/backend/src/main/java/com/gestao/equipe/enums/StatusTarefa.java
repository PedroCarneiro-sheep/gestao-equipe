package com.gestao.equipe.enums;

/**
 * Estados de uma tarefa. Transicoes sao enforced no TarefaService:
 * PENDENTE -> EM_ANDAMENTO -> AGUARDANDO_APROVACAO -> CONCLUIDA, com desvio
 * AGUARDANDO_APROVACAO -> REPROVADA -> EM_ANDAMENTO. {@code atrasada} e uma flag
 * derivada (overlay), nao um estado desta enum.
 */
public enum StatusTarefa {
    PENDENTE,
    EM_ANDAMENTO,
    AGUARDANDO_APROVACAO,
    REPROVADA,
    CONCLUIDA
}
