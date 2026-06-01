package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Organizacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganizacaoRepository extends JpaRepository<Organizacao, UUID> {

    Optional<Organizacao> findBySlug(String slug);

    Optional<Organizacao> findBySlugAndAtivoTrue(String slug);

    boolean existsBySlug(String slug);
}
