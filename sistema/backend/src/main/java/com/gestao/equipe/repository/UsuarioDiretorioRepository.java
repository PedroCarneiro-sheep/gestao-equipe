package com.gestao.equipe.repository;

import com.gestao.equipe.entity.UsuarioDiretorio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioDiretorioRepository extends JpaRepository<UsuarioDiretorio, String> {

    boolean existsByEmail(String email);
}
