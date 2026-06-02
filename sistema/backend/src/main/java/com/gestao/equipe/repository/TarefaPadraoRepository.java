package com.gestao.equipe.repository;

import com.gestao.equipe.entity.TarefaPadrao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TarefaPadraoRepository extends JpaRepository<TarefaPadrao, UUID> {

    List<TarefaPadrao> findBySegmentoIdOrderByTituloAsc(UUID segmentoId);

    List<TarefaPadrao> findAllByOrderByTituloAsc();

    boolean existsBySegmentoId(UUID segmentoId);
}
