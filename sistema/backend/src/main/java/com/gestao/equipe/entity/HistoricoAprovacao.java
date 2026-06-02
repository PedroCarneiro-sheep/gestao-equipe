package com.gestao.equipe.entity;

import com.gestao.equipe.enums.AcaoAprovacao;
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
 * Registro imutavel de uma transicao de aprovacao (RN-03.5). Comentario e
 * obrigatorio quando {@code acao = REPROVADA} (RN-03.2), validado no service.
 */
@Entity
@Table(name = "historico_aprovacoes")
@Getter
@Setter
@NoArgsConstructor
public class HistoricoAprovacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tarefa_id", nullable = false)
    private UUID tarefaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AcaoAprovacao acao;

    @Column(name = "ator_id", nullable = false)
    private UUID atorId;

    @Column(columnDefinition = "text")
    private String comentario;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public HistoricoAprovacao(UUID tarefaId, AcaoAprovacao acao, UUID atorId, String comentario) {
        this.tarefaId = tarefaId;
        this.acao = acao;
        this.atorId = atorId;
        this.comentario = comentario;
    }
}
