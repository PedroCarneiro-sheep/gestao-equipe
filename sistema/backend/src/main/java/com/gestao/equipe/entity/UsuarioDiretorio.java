package com.gestao.equipe.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Lookup global email -> organizacao, usado no login pra descobrir o tenant
 * antes de trocar de schema. Vive no schema {@code public}.
 */
@Entity
@Table(name = "usuario_diretorio", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class UsuarioDiretorio {

    @Id
    private String email;

    @Column(name = "organizacao_id", nullable = false)
    private UUID organizacaoId;

    @Column(nullable = false)
    private boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public UsuarioDiretorio(String email, UUID organizacaoId) {
        this.email = email;
        this.organizacaoId = organizacaoId;
        this.ativo = true;
    }
}
