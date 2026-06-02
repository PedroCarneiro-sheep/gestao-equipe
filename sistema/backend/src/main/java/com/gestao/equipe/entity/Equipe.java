package com.gestao.equipe.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Equipe de uma organizacao (tenant). Cada equipe tem exatamente 1 lider e 1
 * gerente (ambos obrigatorios) e um departamento opcional. Membros sao alocados
 * via {@code usuarios.equipe_id}. FKs como UUID cru, seguindo o padrao de
 * {@link Usuario#getEquipeId()}.
 */
@Entity
@Table(name = "equipes")
@Getter
@Setter
@NoArgsConstructor
public class Equipe {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Column(name = "lider_id", nullable = false)
    private UUID liderId;

    @Column(name = "gerente_id", nullable = false)
    private UUID gerenteId;

    @Column(name = "departamento_id")
    private UUID departamentoId;

    @Column(nullable = false)
    private boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;
}
