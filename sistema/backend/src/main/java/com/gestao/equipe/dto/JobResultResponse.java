package com.gestao.equipe.dto;

/**
 * Resultado de um trigger manual de job (Fase 5). {@code quantidade} = registros
 * afetados (tarefas geradas / marcadas / com prazo proximo).
 */
public record JobResultResponse(String job, int quantidade) {
}
