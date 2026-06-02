package com.gestao.equipe.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Chave composta de {@link TarefaResponsavel} (tarefa_id + usuario_id).
 */
public class TarefaResponsavelId implements Serializable {

    private UUID tarefaId;
    private UUID usuarioId;

    public TarefaResponsavelId() {
    }

    public TarefaResponsavelId(UUID tarefaId, UUID usuarioId) {
        this.tarefaId = tarefaId;
        this.usuarioId = usuarioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TarefaResponsavelId that)) return false;
        return Objects.equals(tarefaId, that.tarefaId) && Objects.equals(usuarioId, that.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tarefaId, usuarioId);
    }
}
