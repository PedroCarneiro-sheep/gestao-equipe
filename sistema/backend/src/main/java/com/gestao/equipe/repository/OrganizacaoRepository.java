package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Organizacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizacaoRepository extends JpaRepository<Organizacao, UUID> {

    List<Organizacao> findByAtivoTrue();

    Optional<Organizacao> findBySlug(String slug);

    Optional<Organizacao> findBySlugAndAtivoTrue(String slug);

    Optional<Organizacao> findBySchemaName(String schemaName);

    boolean existsBySlug(String slug);
}
