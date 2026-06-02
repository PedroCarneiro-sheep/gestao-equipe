package com.gestao.equipe.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Vinculo N:M entre tarefa e membro responsavel (RF-05). Modelado como entidade
 * com chave composta para permitir carregamento/limpeza em lote no service, sem
 * o N+1 de um @ElementCollection lazy.
 */
@Entity
@Table(name = "tarefa_responsaveis")
@IdClass(TarefaResponsavelId.class)
@Getter
@Setter
@NoArgsConstructor
public class TarefaResponsavel {

    @Id
    @Column(name = "tarefa_id", nullable = false)
    private UUID tarefaId;

    @Id
    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    public TarefaResponsavel(UUID tarefaId, UUID usuarioId) {
        this.tarefaId = tarefaId;
        this.usuarioId = usuarioId;
    }
}
