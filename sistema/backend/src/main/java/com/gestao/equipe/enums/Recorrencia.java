package com.gestao.equipe.enums;

/**
 * Recorrencia de uma tarefa. UNICA = avulsa. MENSAL/ANUAL marcam tarefas que
 * servem de base para geracao automatica (Fase 5). Nesta fase o campo e apenas
 * persistido.
 */
public enum Recorrencia {
    UNICA,
    MENSAL,
    ANUAL
}
