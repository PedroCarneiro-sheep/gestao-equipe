package com.gestao.equipe.repository;

import com.gestao.equipe.entity.SegmentoServico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SegmentoServicoRepository extends JpaRepository<SegmentoServico, UUID> {

    List<SegmentoServico> findAllByOrderByNomeAsc();

    boolean existsByNomeIgnoreCase(String nome);
}
