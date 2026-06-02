package com.gestao.equipe.repository;

import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.NivelHierarquico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio de usuarios do tenant atual. Todas as queries rodam no schema
 * resolvido pelo TenantContext (search_path), entao o isolamento por tenant e
 * automatico.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailAndAtivoTrue(String email);

    boolean existsByEmail(String email);

    Optional<Usuario> findByResetToken(String resetToken);

    List<Usuario> findByNivelInOrderByNomeAsc(List<NivelHierarquico> niveis);

    List<Usuario> findAllByOrderByNomeAsc();
}
