package com.gestao.equipe.repository;

import com.gestao.equipe.entity.HistoricoAprovacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HistoricoAprovacaoRepository extends JpaRepository<HistoricoAprovacao, UUID> {

    List<HistoricoAprovacao> findByTarefaIdOrderByCriadoEmAsc(UUID tarefaId);
}
