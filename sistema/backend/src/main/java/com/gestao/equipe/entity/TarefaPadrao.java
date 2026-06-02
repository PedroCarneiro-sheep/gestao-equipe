package com.gestao.equipe.entity;

import com.gestao.equipe.enums.Periodicidade;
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

import java.time.Instant;
import java.util.UUID;

/**
 * Tarefa padrao: template de tarefa recorrente associado a um segmento. A geracao
 * automatica de tarefas a partir destes templates e feita na Fase 5 (scheduler).
 */
@Entity
@Table(name = "tarefas_padrao")
@Getter
@Setter
@NoArgsConstructor
public class TarefaPadrao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "segmento_id", nullable = false)
    private UUID segmentoId;

    @Column(nullable = false)
    private String titulo;

    @Column(columnDefinition = "text")
    private String descricao;

    /** Mensal: dia do mes (1-31). Anual: dia do ano (1-365). Sob demanda: nulo. */
    @Column(name = "dia_referencia")
    private Integer diaReferencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Periodicidade periodicidade;

    @Column(nullable = false)
    private boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;
}
