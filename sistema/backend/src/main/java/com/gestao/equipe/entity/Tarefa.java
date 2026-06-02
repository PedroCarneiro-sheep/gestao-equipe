package com.gestao.equipe.entity;

import com.gestao.equipe.enums.Prioridade;
import com.gestao.equipe.enums.Recorrencia;
import com.gestao.equipe.enums.StatusTarefa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Tarefa de uma equipe. FKs como UUID cru (padrao do projeto). Os responsaveis
 * (N:M) vivem em {@link TarefaResponsavel} e sao geridos pelo service. A flag
 * {@code atrasada} persistida e atualizada pelo cron (Fase 5); nas respostas a
 * API calcula o atraso de forma derivada.
 */
@Entity
@Table(name = "tarefas")
@Getter
@Setter
@NoArgsConstructor
public class Tarefa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String titulo;

    @Column(columnDefinition = "text")
    private String descricao;

    @Column(name = "segmento_id", nullable = false)
    private UUID segmentoId;

    @Column(name = "tarefa_padrao_id")
    private UUID tarefaPadraoId;

    @Column(name = "equipe_id", nullable = false)
    private UUID equipeId;

    @Column(name = "criada_por", nullable = false)
    private UUID criadaPor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Prioridade prioridade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTarefa status = StatusTarefa.PENDENTE;

    @Column(nullable = false)
    private boolean atrasada = false;

    @Column(nullable = false)
    private LocalDate prazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Recorrencia recorrencia = Recorrencia.UNICA;

    @Column(columnDefinition = "text")
    private String observacoes;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em")
    private Instant atualizadoEm;
}
