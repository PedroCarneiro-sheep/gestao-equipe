package com.gestao.equipe.repository;

import com.gestao.equipe.entity.TarefaResponsavel;
import com.gestao.equipe.entity.TarefaResponsavelId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TarefaResponsavelRepository extends JpaRepository<TarefaResponsavel, TarefaResponsavelId> {

    List<TarefaResponsavel> findByTarefaId(UUID tarefaId);

    List<TarefaResponsavel> findByTarefaIdIn(Collection<UUID> tarefaIds);

    List<TarefaResponsavel> findByUsuarioId(UUID usuarioId);

    boolean existsByTarefaIdAndUsuarioId(UUID tarefaId, UUID usuarioId);

    void deleteByTarefaId(UUID tarefaId);
}
