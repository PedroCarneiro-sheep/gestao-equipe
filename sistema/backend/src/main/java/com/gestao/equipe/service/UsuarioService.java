package com.gestao.equipe.service;

import com.gestao.equipe.dto.AlterarSenhaRequest;
import com.gestao.equipe.dto.AtualizarUsuarioRequest;
import com.gestao.equipe.dto.CriarUsuarioRequest;
import com.gestao.equipe.dto.UsuarioResponse;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.NivelHierarquico;
import com.gestao.equipe.repository.UsuarioRepository;
import com.gestao.equipe.security.AuthPrincipal;
import com.gestao.equipe.security.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.gestao.equipe.enums.NivelHierarquico.ADMINISTRADOR;
import static com.gestao.equipe.enums.NivelHierarquico.GERENTE;
import static com.gestao.equipe.enums.NivelHierarquico.LIDER;
import static com.gestao.equipe.enums.NivelHierarquico.MEMBRO;

/**
 * CRUD de usuarios com escopo hierarquico. A matriz {@link #PODE_CRIAR} define quem
 * cria quem (RN-01). A alocacao de MEMBRO em equipe especifica e o filtro de
 * visibilidade por equipe sao refinados na Fase 3 (quando equipes existem).
 */
@Service
public class UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);

    /** Quem (chave) pode criar quais niveis (valor). MEMBRO nao cria ninguem. */
    private static final Map<NivelHierarquico, Set<NivelHierarquico>> PODE_CRIAR = Map.of(
            ADMINISTRADOR, EnumSet.of(GERENTE, LIDER, MEMBRO),
            GERENTE, EnumSet.of(LIDER, MEMBRO),
            LIDER, EnumSet.of(MEMBRO));

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          CurrentUser currentUser) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    @Transactional
    public UsuarioResponse criar(CriarUsuarioRequest req) {
        NivelHierarquico criadorNivel = currentUser.nivel();
        NivelHierarquico novoNivel = req.nivel();

        if (!PODE_CRIAR.getOrDefault(criadorNivel, Set.of()).contains(novoNivel)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    criadorNivel + " nao pode criar usuario " + novoNivel);
        }

        String email = req.email().toLowerCase().trim();
        if (usuarioRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ja cadastrado: " + email);
        }

        Usuario usuario = new Usuario();
        usuario.setNome(req.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(req.senha()));
        usuario.setNivel(novoNivel);
        usuario.setEquipeId(novoNivel == MEMBRO ? req.equipeId() : null);
        usuario.setAtivo(true);
        usuario = usuarioRepository.save(usuario);

        // Preferencias de notificacao (linha default) sao criadas no modulo de
        // notificacoes (Fase 7), que tambem fara backfill dos usuarios ja existentes.

        log.info("Usuario criado: {} ({}) por {}", usuario.getEmail(), novoNivel, criadorNivel);
        return UsuarioResponse.from(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        AuthPrincipal atual = currentUser.get();
        List<Usuario> usuarios = switch (atual.nivel()) {
            case ADMINISTRADOR, GERENTE -> usuarioRepository.findAllByOrderByNomeAsc();
            case LIDER -> usuarioRepository.findByNivelInOrderByNomeAsc(List.of(LIDER, MEMBRO));
            case MEMBRO -> usuarioRepository.findById(atual.usuarioId()).map(List::of).orElse(List.of());
        };
        return usuarios.stream().map(UsuarioResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obter(UUID id) {
        AuthPrincipal atual = currentUser.get();
        if (atual.nivel() == MEMBRO && !atual.usuarioId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para ver este usuario");
        }
        return UsuarioResponse.from(buscar(id));
    }

    @Transactional
    public UsuarioResponse atualizar(UUID id, AtualizarUsuarioRequest req) {
        AuthPrincipal atual = currentUser.get();
        if (atual.nivel() == MEMBRO || atual.nivel() == LIDER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para editar usuarios");
        }
        Usuario usuario = buscar(id);
        if (usuario.getId().equals(atual.usuarioId()) && !req.ativo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voce nao pode desativar a si mesmo");
        }
        usuario.setNome(req.nome().trim());
        usuario.setAtivo(req.ativo());
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public void alterarSenha(AlterarSenhaRequest req) {
        Usuario usuario = buscar(currentUser.id());
        if (!passwordEncoder.matches(req.senhaAtual(), usuario.getSenhaHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha atual incorreta");
        }
        usuario.setSenhaHash(passwordEncoder.encode(req.novaSenha()));
        usuarioRepository.save(usuario);
        log.info("Senha alterada por {}", usuario.getEmail());
    }

    private Usuario buscar(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario nao encontrado"));
    }
}
