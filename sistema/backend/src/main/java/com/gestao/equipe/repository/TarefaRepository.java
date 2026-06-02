package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Tarefa;
import com.gestao.equipe.enums.StatusTarefa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TarefaRepository extends JpaRepository<Tarefa, UUID> {

    List<Tarefa> findByEquipeIdInOrderByPrazoAsc(Collection<UUID> equipeIds);

    List<Tarefa> findByEquipeIdInAndStatusOrderByPrazoAsc(Collection<UUID> equipeIds, StatusTarefa status);

    List<Tarefa> findByIdInOrderByPrazoAsc(Collection<UUID> ids);

    List<Tarefa> findAllByOrderByPrazoAsc();

    List<Tarefa> findByStatusOrderByPrazoAsc(StatusTarefa status);

    boolean existsBySegmentoId(UUID segmentoId);
}
