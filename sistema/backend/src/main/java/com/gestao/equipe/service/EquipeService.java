package com.gestao.equipe.service;

import com.gestao.equipe.dto.AtualizarEquipeRequest;
import com.gestao.equipe.dto.CriarEquipeRequest;
import com.gestao.equipe.dto.EquipeResponse;
import com.gestao.equipe.entity.Departamento;
import com.gestao.equipe.entity.Equipe;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.NivelHierarquico;
import com.gestao.equipe.repository.DepartamentoRepository;
import com.gestao.equipe.repository.EquipeRepository;
import com.gestao.equipe.repository.UsuarioRepository;
import com.gestao.equipe.security.AuthPrincipal;
import com.gestao.equipe.security.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * CRUD de equipes com validacao de papeis e escopo hierarquico:
 * <ul>
 *   <li>ADMINISTRADOR: cria/edita qualquer equipe, escolhe o gerente.</li>
 *   <li>GERENTE: cria/edita equipes que supervisiona (gerente = ele mesmo).</li>
 *   <li>LIDER: apenas le as equipes que lidera.</li>
 * </ul>
 * Um lider pode liderar varias equipes (sem exclusividade). Exclusao e logica.
 */
@Service
public class EquipeService {

    private static final Logger log = LoggerFactory.getLogger(EquipeService.class);

    private final EquipeRepository equipeRepository;
    private final UsuarioRepository usuarioRepository;
    private final DepartamentoRepository departamentoRepository;
    private final CurrentUser currentUser;

    public EquipeService(EquipeRepository equipeRepository,
                         UsuarioRepository usuarioRepository,
                         DepartamentoRepository departamentoRepository,
                         CurrentUser currentUser) {
        this.equipeRepository = equipeRepository;
        this.usuarioRepository = usuarioRepository;
        this.departamentoRepository = departamentoRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<EquipeResponse> listar() {
        AuthPrincipal atual = currentUser.get();
        List<Equipe> equipes = switch (atual.nivel()) {
            case ADMINISTRADOR -> equipeRepository.findAllByOrderByNomeAsc();
            case GERENTE -> equipeRepository.findByGerenteIdOrderByNomeAsc(atual.usuarioId());
            case LIDER -> equipeRepository.findByLiderIdOrderByNomeAsc(atual.usuarioId());
            case MEMBRO -> List.of();
        };
        return montarResponses(equipes);
    }

    @Transactional
    public EquipeResponse criar(CriarEquipeRequest req) {
        AuthPrincipal atual = currentUser.get();
        UUID gerenteId = resolverGerente(atual, req.gerenteId());

        validarLider(req.liderId());
        validarGerente(gerenteId);
        validarDepartamento(req.departamentoId());

        Equipe e = new Equipe();
        e.setNome(req.nome().trim());
        e.setLiderId(req.liderId());
        e.setGerenteId(gerenteId);
        e.setDepartamentoId(req.departamentoId());
        e.setAtivo(true);
        e = equipeRepository.save(e);

        log.info("Equipe criada: {} (lider={}, gerente={}) por {}",
                e.getNome(), e.getLiderId(), e.getGerenteId(), atual.nivel());
        return montarResponses(List.of(e)).get(0);
    }

    @Transactional
    public EquipeResponse atualizar(UUID id, AtualizarEquipeRequest req) {
        AuthPrincipal atual = currentUser.get();
        Equipe e = buscar(id);
        garantirGestaoPermitida(atual, e);

        // Gerente nao pode transferir a equipe para outro gerente (perderia visibilidade).
        UUID gerenteId = (atual.nivel() == NivelHierarquico.GERENTE) ? atual.usuarioId() : req.gerenteId();

        validarLider(req.liderId());
        validarGerente(gerenteId);
        validarDepartamento(req.departamentoId());

        if (e.isAtivo() && !req.ativo() && usuarioRepository.countByEquipeIdAndAtivoTrue(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nao e possivel desativar: ha membros alocados nesta equipe. Realoque-os antes.");
        }

        e.setNome(req.nome().trim());
        e.setLiderId(req.liderId());
        e.setGerenteId(gerenteId);
        e.setDepartamentoId(req.departamentoId());
        e.setAtivo(req.ativo());
        return montarResponses(List.of(equipeRepository.save(e))).get(0);
    }

    /** Gerente so gerencia equipes que supervisiona; admin gerencia todas. */
    private void garantirGestaoPermitida(AuthPrincipal atual, Equipe e) {
        if (atual.nivel() == NivelHierarquico.GERENTE && !e.getGerenteId().equals(atual.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta equipe nao e supervisionada por voce");
        }
    }

    private UUID resolverGerente(AuthPrincipal atual, UUID gerenteIdReq) {
        if (atual.nivel() == NivelHierarquico.GERENTE) {
            return atual.usuarioId();
        }
        if (gerenteIdReq == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "gerenteId e obrigatorio");
        }
        return gerenteIdReq;
    }

    private void validarLider(UUID liderId) {
        Usuario lider = usuarioRepository.findById(liderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lider inexistente"));
        if (lider.getNivel() != NivelHierarquico.LIDER || !lider.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usuario informado nao e um lider ativo");
        }
    }

    private void validarGerente(UUID gerenteId) {
        Usuario gerente = usuarioRepository.findById(gerenteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gerente inexistente"));
        if (gerente.getNivel() != NivelHierarquico.GERENTE || !gerente.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usuario informado nao e um gerente ativo");
        }
    }

    private void validarDepartamento(UUID departamentoId) {
        if (departamentoId == null) return;
        Departamento d = departamentoRepository.findById(departamentoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Departamento inexistente"));
        if (!d.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Departamento inativo");
        }
    }

    /** Resolve nomes (lider/gerente/departamento) e contagem de membros em lote (evita N+1). */
    private List<EquipeResponse> montarResponses(List<Equipe> equipes) {
        if (equipes.isEmpty()) return List.of();

        Set<UUID> usuarioIds = new HashSet<>();
        Set<UUID> deptIds = new HashSet<>();
        for (Equipe e : equipes) {
            usuarioIds.add(e.getLiderId());
            usuarioIds.add(e.getGerenteId());
            if (e.getDepartamentoId() != null) deptIds.add(e.getDepartamentoId());
        }

        Map<UUID, String> nomeUsuario = usuarioRepository.findAllById(usuarioIds).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
        Map<UUID, String> nomeDept = deptIds.isEmpty() ? Map.of()
                : departamentoRepository.findAllById(deptIds).stream()
                        .collect(Collectors.toMap(Departamento::getId, Departamento::getNome));

        return equipes.stream().map(e -> EquipeResponse.from(
                e,
                nomeUsuario.get(e.getLiderId()),
                nomeUsuario.get(e.getGerenteId()),
                e.getDepartamentoId() == null ? null : nomeDept.get(e.getDepartamentoId()),
                usuarioRepository.countByEquipeIdAndAtivoTrue(e.getId())
        )).toList();
    }

    private Equipe buscar(UUID id) {
        return equipeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipe nao encontrada"));
    }
}
