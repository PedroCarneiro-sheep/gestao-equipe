package com.gestao.equipe.enums;

/**
 * Periodicidade de uma tarefa padrao (template de recorrencia).
 * Espelha o CHECK constraint de {@code tarefas_padrao} na migracao V1.
 */
public enum Periodicidade {
    MENSAL,
    ANUAL,
    SOB_DEMANDA
}
