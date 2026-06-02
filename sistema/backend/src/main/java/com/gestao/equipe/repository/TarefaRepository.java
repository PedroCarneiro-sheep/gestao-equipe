package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Tarefa;
import com.gestao.equipe.enums.Recorrencia;
import com.gestao.equipe.enums.StatusTarefa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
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

    // ===== Recorrencia / monitores (Fase 5) =====

    List<Tarefa> findByRecorrenciaIn(Collection<Recorrencia> recorrencias);

    /** Idempotencia da geracao: ja existe ocorrencia da serie para aquele prazo? */
    boolean existsByEquipeIdAndTituloAndRecorrenciaAndPrazo(
            UUID equipeId, String titulo, Recorrencia recorrencia, LocalDate prazo);

    List<Tarefa> findByPrazoAndStatusNot(LocalDate prazo, StatusTarefa status);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Tarefa t SET t.atrasada = true "
            + "WHERE t.prazo < :hoje AND t.status <> :concluida AND t.atrasada = false")
    int marcarAtrasadas(@Param("hoje") LocalDate hoje, @Param("concluida") StatusTarefa concluida);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Tarefa t SET t.atrasada = false "
            + "WHERE t.atrasada = true AND t.status = :concluida")
    int limparAtrasadaDeConcluidas(@Param("concluida") StatusTarefa concluida);
}
