package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Equipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EquipeRepository extends JpaRepository<Equipe, UUID> {

    List<Equipe> findAllByOrderByNomeAsc();

    List<Equipe> findByLiderIdOrderByNomeAsc(UUID liderId);

    List<Equipe> findByGerenteIdOrderByNomeAsc(UUID gerenteId);

    boolean existsByDepartamentoIdAndAtivoTrue(UUID departamentoId);
}
