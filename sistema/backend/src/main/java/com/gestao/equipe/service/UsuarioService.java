package com.gestao.equipe.service;

import com.gestao.equipe.dto.AlterarSenhaRequest;
import com.gestao.equipe.dto.AtualizarUsuarioRequest;
import com.gestao.equipe.dto.CriarUsuarioRequest;
import com.gestao.equipe.dto.UsuarioResponse;
import com.gestao.equipe.entity.Equipe;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.NivelHierarquico;
import com.gestao.equipe.repository.EquipeRepository;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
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
    private final EquipeRepository equipeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          EquipeRepository equipeRepository,
                          PasswordEncoder passwordEncoder,
                          CurrentUser currentUser) {
        this.usuarioRepository = usuarioRepository;
        this.equipeRepository = equipeRepository;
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
            // ADMIN ve todos. GERENTE ve gerentes + lideres (nao ve membros
            // individuais — RN-01.3; membros aparecem agregados nos dashboards).
            case ADMINISTRADOR -> usuarioRepository.findAllByOrderByNomeAsc();
            case GERENTE -> usuarioRepository.findByNivelInOrderByNomeAsc(List.of(GERENTE, LIDER));
            case LIDER -> visiveisParaLider(atual.usuarioId());
            case MEMBRO -> usuarioRepository.findById(atual.usuarioId()).map(List::of).orElse(List.of());
        };
        return usuarios.stream().map(UsuarioResponse::from).toList();
    }

    /**
     * Membros que o usuario atual pode alocar numa equipe (popula o dropdown de
     * alocacao). ADMIN: todos os membros ativos. LIDER: membros sem equipe (pool
     * livre) + os ja alocados nas equipes que ele lidera.
     */
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarAlocaveis() {
        AuthPrincipal atual = currentUser.get();
        List<Usuario> membros = usuarioRepository.findByNivelAndAtivoTrueOrderByNomeAsc(MEMBRO);

        if (atual.nivel() == ADMINISTRADOR) {
            return membros.stream().map(UsuarioResponse::from).toList();
        }
        if (atual.nivel() == LIDER) {
            Set<UUID> minhasEquipes = equipeRepository.findByLiderIdOrderByNomeAsc(atual.usuarioId()).stream()
                    .map(Equipe::getId).collect(java.util.stream.Collectors.toSet());
            return membros.stream()
                    .filter(m -> m.getEquipeId() == null || minhasEquipes.contains(m.getEquipeId()))
                    .map(UsuarioResponse::from).toList();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para alocar membros");
    }

    /** Lider ve a si mesmo + os membros das equipes que lidera (uniao, sem duplicar). */
    private List<Usuario> visiveisParaLider(UUID liderId) {
        List<UUID> equipeIds = equipeRepository.findByLiderIdOrderByNomeAsc(liderId).stream()
                .map(Equipe::getId).toList();

        Map<UUID, Usuario> porId = new LinkedHashMap<>();
        usuarioRepository.findById(liderId).ifPresent(u -> porId.put(u.getId(), u));
        if (!equipeIds.isEmpty()) {
            for (Usuario membro : usuarioRepository.findByEquipeIdInOrderByNomeAsc(equipeIds)) {
                porId.putIfAbsent(membro.getId(), membro);
            }
        }
        List<Usuario> resultado = new ArrayList<>(porId.values());
        resultado.sort(Comparator.comparing(Usuario::getNome, String.CASE_INSENSITIVE_ORDER));
        return resultado;
    }

    /**
     * Aloca um MEMBRO em uma equipe (ou remove, quando {@code equipeId} e nulo).
     * ADMIN move qualquer membro entre quaisquer equipes; LIDER so mexe nas equipes
     * que lidera (adiciona membro sem equipe / remove membro da propria equipe).
     */
    @Transactional
    public UsuarioResponse alocarEmEquipe(UUID usuarioId, UUID equipeId) {
        AuthPrincipal atual = currentUser.get();
        if (atual.nivel() != ADMINISTRADOR && atual.nivel() != LIDER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para alocar membros");
        }

        Usuario alvo = buscar(usuarioId);
        if (alvo.getNivel() != MEMBRO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas MEMBRO pode ser alocado em equipe");
        }

        Equipe destino = null;
        if (equipeId != null) {
            destino = equipeRepository.findById(equipeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equipe inexistente"));
            if (!destino.isAtivo()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equipe inativa");
            }
        }

        if (atual.nivel() == LIDER) {
            validarAlocacaoLider(atual.usuarioId(), alvo, destino);
        }

        alvo.setEquipeId(equipeId);
        Usuario salvo = usuarioRepository.save(alvo);
        log.info("Membro {} alocado na equipe {} por {}", salvo.getEmail(), equipeId, atual.nivel());
        return UsuarioResponse.from(salvo);
    }

    /**
     * Lider so pode: (a) adicionar a uma equipe sua um membro sem equipe ou ja seu;
     * (b) remover de uma equipe sua um membro que ja esta nela. Nunca tomar membro
     * de equipe de outro lider.
     */
    private void validarAlocacaoLider(UUID liderId, Usuario alvo, Equipe destino) {
        UUID equipeAtual = alvo.getEquipeId();
        boolean origemEhMinha = equipeAtual != null && lideradaPor(equipeAtual, liderId);

        if (destino == null) { // remocao
            if (!origemEhMinha) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Membro nao pertence a uma equipe sua");
            }
            return;
        }
        if (!lideradaPor(destino.getId(), liderId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Voce nao lidera a equipe de destino");
        }
        if (equipeAtual != null && !origemEhMinha) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Membro ja pertence a equipe de outro lider");
        }
    }

    private boolean lideradaPor(UUID equipeId, UUID liderId) {
        return equipeRepository.findById(equipeId)
                .map(eq -> eq.getLiderId().equals(liderId))
                .orElse(false);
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
