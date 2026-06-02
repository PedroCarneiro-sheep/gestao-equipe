package com.gestao.equipe.service;

import com.gestao.equipe.dto.AtribuirResponsaveisRequest;
import com.gestao.equipe.dto.AtualizarTarefaRequest;
import com.gestao.equipe.dto.CriarTarefaRequest;
import com.gestao.equipe.dto.HistoricoAprovacaoResponse;
import com.gestao.equipe.dto.TarefaResponse;
import com.gestao.equipe.entity.Equipe;
import com.gestao.equipe.entity.HistoricoAprovacao;
import com.gestao.equipe.entity.SegmentoServico;
import com.gestao.equipe.entity.Tarefa;
import com.gestao.equipe.entity.TarefaResponsavel;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.enums.AcaoAprovacao;
import com.gestao.equipe.enums.NivelHierarquico;
import com.gestao.equipe.enums.Recorrencia;
import com.gestao.equipe.enums.StatusTarefa;
import com.gestao.equipe.repository.EquipeRepository;
import com.gestao.equipe.repository.HistoricoAprovacaoRepository;
import com.gestao.equipe.repository.SegmentoServicoRepository;
import com.gestao.equipe.repository.TarefaRepository;
import com.gestao.equipe.repository.TarefaResponsavelRepository;
import com.gestao.equipe.repository.UsuarioRepository;
import com.gestao.equipe.security.AuthPrincipal;
import com.gestao.equipe.security.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Logica central de tarefas: criacao com escopo, atribuicao de responsaveis,
 * estado-maquina (PENDENTE -> EM_ANDAMENTO -> AGUARDANDO_APROVACAO ->
 * CONCLUIDA, com desvio REPROVADA -> EM_ANDAMENTO) e visibilidade RBAC. Tudo
 * enforced aqui (defense-in-depth com os @PreAuthorize do controller).
 */
@Service
public class TarefaService {

    private static final Logger log = LoggerFactory.getLogger(TarefaService.class);

    private final TarefaRepository tarefaRepository;
    private final TarefaResponsavelRepository responsavelRepository;
    private final HistoricoAprovacaoRepository historicoRepository;
    private final EquipeRepository equipeRepository;
    private final SegmentoServicoRepository segmentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CurrentUser currentUser;

    public TarefaService(TarefaRepository tarefaRepository,
                         TarefaResponsavelRepository responsavelRepository,
                         HistoricoAprovacaoRepository historicoRepository,
                         EquipeRepository equipeRepository,
                         SegmentoServicoRepository segmentoRepository,
                         UsuarioRepository usuarioRepository,
                         CurrentUser currentUser) {
        this.tarefaRepository = tarefaRepository;
        this.responsavelRepository = responsavelRepository;
        this.historicoRepository = historicoRepository;
        this.equipeRepository = equipeRepository;
        this.segmentoRepository = segmentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.currentUser = currentUser;
    }

    // ===================== Leitura =====================

    @Transactional(readOnly = true)
    public List<TarefaResponse> listar(StatusTarefa filtroStatus, UUID filtroEquipe) {
        AuthPrincipal atual = currentUser.get();
        List<Tarefa> base = switch (atual.nivel()) {
            case ADMINISTRADOR -> tarefaRepository.findAllByOrderByPrazoAsc();
            case GERENTE -> tarefasDasEquipes(equipeIdsDoGerente(atual.usuarioId()));
            case LIDER -> tarefasDasEquipes(equipeIdsDoLider(atual.usuarioId()));
            case MEMBRO -> tarefaRepository.findByIdInOrderByPrazoAsc(tarefaIdsDoMembro(atual.usuarioId()));
        };
        List<Tarefa> filtradas = base.stream()
                .filter(t -> filtroStatus == null || t.getStatus() == filtroStatus)
                .filter(t -> filtroEquipe == null || filtroEquipe.equals(t.getEquipeId()))
                .toList();
        return montar(filtradas, false);
    }

    @Transactional(readOnly = true)
    public TarefaResponse obter(UUID id) {
        Tarefa tarefa = buscar(id);
        if (!podeVer(tarefa, currentUser.get())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para ver esta tarefa");
        }
        return montar(List.of(tarefa), true).get(0);
    }

    // ===================== Criacao / edicao =====================

    @Transactional
    public TarefaResponse criar(CriarTarefaRequest req) {
        AuthPrincipal atual = currentUser.get();
        Equipe equipe = equipeAtiva(req.equipeId());
        autorizarCriacaoNaEquipe(atual, equipe);
        segmentoAtivo(req.segmentoId());
        validarPrazo(req.prazo());

        Tarefa t = new Tarefa();
        t.setTitulo(req.titulo().trim());
        t.setDescricao(normalizar(req.descricao()));
        t.setSegmentoId(req.segmentoId());
        t.setEquipeId(req.equipeId());
        t.setCriadaPor(atual.usuarioId());
        t.setPrioridade(req.prioridade());
        t.setStatus(StatusTarefa.PENDENTE);
        t.setPrazo(req.prazo());
        t.setRecorrencia(req.recorrencia() == null ? Recorrencia.UNICA : req.recorrencia());
        t.setObservacoes(normalizar(req.observacoes()));
        t = tarefaRepository.save(t);

        // Gerente cria demanda macro (sem responsaveis); lider/admin podem ja atribuir.
        List<UUID> ids = req.responsavelIds() == null ? List.of() : req.responsavelIds();
        if (!ids.isEmpty()) {
            if (atual.nivel() == NivelHierarquico.GERENTE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Gerente cria demanda macro sem responsaveis; o lider da equipe atribui depois");
            }
            substituirResponsaveis(t, ids);
        }

        log.info("Tarefa criada: {} (equipe={}) por {}", t.getTitulo(), t.getEquipeId(), atual.nivel());
        return montar(List.of(t), false).get(0);
    }

    @Transactional
    public TarefaResponse atualizar(UUID id, AtualizarTarefaRequest req) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = buscar(id);
        if (!podeGerenciar(t, atual)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para editar esta tarefa");
        }
        if (t.getStatus() == StatusTarefa.CONCLUIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tarefa concluida nao pode ser editada");
        }
        segmentoAtivo(req.segmentoId());
        if (!req.prazo().equals(t.getPrazo())) {
            validarPrazo(req.prazo());
        }
        t.setTitulo(req.titulo().trim());
        t.setDescricao(normalizar(req.descricao()));
        t.setSegmentoId(req.segmentoId());
        t.setPrioridade(req.prioridade());
        t.setPrazo(req.prazo());
        if (req.recorrencia() != null) t.setRecorrencia(req.recorrencia());
        t.setObservacoes(normalizar(req.observacoes()));
        return montar(List.of(tarefaRepository.save(t)), false).get(0);
    }

    @Transactional
    public TarefaResponse atribuirResponsaveis(UUID id, AtribuirResponsaveisRequest req) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = buscar(id);
        // Gerente nao gerencia membro individual (RN-01.3): so lider da equipe ou admin.
        if (!(atual.nivel() == NivelHierarquico.ADMINISTRADOR || ehLiderDaEquipe(t, atual))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas o lider da equipe (ou admin) atribui responsaveis");
        }
        if (t.getStatus() == StatusTarefa.CONCLUIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tarefa concluida nao aceita mudanca de responsaveis");
        }
        substituirResponsaveis(t, req.responsavelIds());
        return montar(List.of(t), false).get(0);
    }

    // ===================== Estado-maquina =====================

    @Transactional
    public TarefaResponse iniciar(UUID id) {
        Tarefa t = exigirResponsavel(id);
        exigirStatus(t, StatusTarefa.PENDENTE);
        t.setStatus(StatusTarefa.EM_ANDAMENTO);
        return montar(List.of(tarefaRepository.save(t)), false).get(0);
    }

    @Transactional
    public TarefaResponse enviar(UUID id) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = exigirResponsavel(id);
        exigirStatus(t, StatusTarefa.EM_ANDAMENTO);
        t.setStatus(StatusTarefa.AGUARDANDO_APROVACAO);
        tarefaRepository.save(t);
        historicoRepository.save(new HistoricoAprovacao(t.getId(), AcaoAprovacao.ENVIADA_APROVACAO, atual.usuarioId(), null));
        return montar(List.of(t), false).get(0);
    }

    @Transactional
    public TarefaResponse retomar(UUID id) {
        Tarefa t = exigirResponsavel(id);
        exigirStatus(t, StatusTarefa.REPROVADA);
        t.setStatus(StatusTarefa.EM_ANDAMENTO);
        return montar(List.of(tarefaRepository.save(t)), false).get(0);
    }

    @Transactional
    public TarefaResponse aprovar(UUID id) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = exigirAprovador(id);
        exigirStatus(t, StatusTarefa.AGUARDANDO_APROVACAO);
        t.setStatus(StatusTarefa.CONCLUIDA);
        tarefaRepository.save(t);
        historicoRepository.save(new HistoricoAprovacao(t.getId(), AcaoAprovacao.APROVADA, atual.usuarioId(), null));
        return montar(List.of(t), true).get(0);
    }

    @Transactional
    public TarefaResponse reprovar(UUID id, String comentario) {
        AuthPrincipal atual = currentUser.get();
        if (comentario == null || comentario.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comentario e obrigatorio ao reprovar");
        }
        Tarefa t = exigirAprovador(id);
        exigirStatus(t, StatusTarefa.AGUARDANDO_APROVACAO);
        t.setStatus(StatusTarefa.REPROVADA);
        tarefaRepository.save(t);
        historicoRepository.save(new HistoricoAprovacao(t.getId(), AcaoAprovacao.REPROVADA, atual.usuarioId(), comentario.trim()));
        return montar(List.of(t), true).get(0);
    }

    // ===================== Autorizacao / validacao =====================

    private void autorizarCriacaoNaEquipe(AuthPrincipal atual, Equipe equipe) {
        boolean ok = switch (atual.nivel()) {
            case ADMINISTRADOR -> true;
            case GERENTE -> equipe.getGerenteId().equals(atual.usuarioId());
            case LIDER -> equipe.getLiderId().equals(atual.usuarioId());
            case MEMBRO -> false;
        };
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissao para criar tarefa nesta equipe");
        }
    }

    private boolean podeVer(Tarefa t, AuthPrincipal atual) {
        return switch (atual.nivel()) {
            case ADMINISTRADOR -> true;
            case GERENTE -> equipeIdsDoGerente(atual.usuarioId()).contains(t.getEquipeId());
            case LIDER -> equipeIdsDoLider(atual.usuarioId()).contains(t.getEquipeId());
            case MEMBRO -> responsavelRepository.existsByTarefaIdAndUsuarioId(t.getId(), atual.usuarioId());
        };
    }

    private boolean podeGerenciar(Tarefa t, AuthPrincipal atual) {
        return switch (atual.nivel()) {
            case ADMINISTRADOR -> true;
            case GERENTE -> equipeIdsDoGerente(atual.usuarioId()).contains(t.getEquipeId());
            case LIDER -> equipeIdsDoLider(atual.usuarioId()).contains(t.getEquipeId());
            case MEMBRO -> false;
        };
    }

    private boolean ehLiderDaEquipe(Tarefa t, AuthPrincipal atual) {
        return atual.nivel() == NivelHierarquico.LIDER
                && equipeRepository.findById(t.getEquipeId())
                        .map(e -> e.getLiderId().equals(atual.usuarioId()))
                        .orElse(false);
    }

    /** Transicoes do membro exigem que o ator seja responsavel pela tarefa. */
    private Tarefa exigirResponsavel(UUID id) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = buscar(id);
        if (!responsavelRepository.existsByTarefaIdAndUsuarioId(id, atual.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Voce nao e responsavel por esta tarefa");
        }
        return t;
    }

    /** Aprovar/reprovar: lider da equipe da tarefa ou admin (RN-03.1). */
    private Tarefa exigirAprovador(UUID id) {
        AuthPrincipal atual = currentUser.get();
        Tarefa t = buscar(id);
        boolean ok = atual.nivel() == NivelHierarquico.ADMINISTRADOR || ehLiderDaEquipe(t, atual);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas o lider da equipe (ou admin) pode aprovar/reprovar");
        }
        return t;
    }

    private static void exigirStatus(Tarefa t, StatusTarefa esperado) {
        if (t.getStatus() != esperado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transicao invalida: tarefa esta " + t.getStatus() + ", esperado " + esperado);
        }
    }

    private void validarPrazo(LocalDate prazo) {
        if (prazo.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prazo nao pode ser retroativo");
        }
    }

    private Equipe equipeAtiva(UUID equipeId) {
        Equipe e = equipeRepository.findById(equipeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equipe inexistente"));
        if (!e.isAtivo()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equipe inativa");
        return e;
    }

    private void segmentoAtivo(UUID segmentoId) {
        SegmentoServico s = segmentoRepository.findById(segmentoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Segmento inexistente"));
        if (!s.isAtivo()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Segmento inativo");
    }

    /** Valida e regrava o conjunto de responsaveis (todos MEMBRO da equipe da tarefa). */
    private void substituirResponsaveis(Tarefa t, List<UUID> idsBrutos) {
        Set<UUID> ids = new LinkedHashSet<>(idsBrutos);
        for (UUID uid : ids) {
            Usuario u = usuarioRepository.findById(uid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Responsavel inexistente: " + uid));
            if (u.getNivel() != NivelHierarquico.MEMBRO || !u.isAtivo()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Responsavel deve ser um membro ativo: " + u.getEmail());
            }
            if (!t.getEquipeId().equals(u.getEquipeId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Membro nao pertence a equipe da tarefa: " + u.getEmail());
            }
        }
        responsavelRepository.deleteByTarefaId(t.getId());
        responsavelRepository.flush();
        for (UUID uid : ids) {
            responsavelRepository.save(new TarefaResponsavel(t.getId(), uid));
        }
    }

    // ===================== Escopo helpers =====================

    private Set<UUID> equipeIdsDoLider(UUID liderId) {
        return equipeRepository.findByLiderIdOrderByNomeAsc(liderId).stream()
                .map(Equipe::getId).collect(Collectors.toSet());
    }

    private Set<UUID> equipeIdsDoGerente(UUID gerenteId) {
        return equipeRepository.findByGerenteIdOrderByNomeAsc(gerenteId).stream()
                .map(Equipe::getId).collect(Collectors.toSet());
    }

    private List<UUID> tarefaIdsDoMembro(UUID usuarioId) {
        return responsavelRepository.findByUsuarioId(usuarioId).stream()
                .map(TarefaResponsavel::getTarefaId).toList();
    }

    private List<Tarefa> tarefasDasEquipes(Set<UUID> equipeIds) {
        return equipeIds.isEmpty() ? List.of() : tarefaRepository.findByEquipeIdInOrderByPrazoAsc(equipeIds);
    }

    private Tarefa buscar(UUID id) {
        return tarefaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa nao encontrada"));
    }

    private static String normalizar(String texto) {
        if (texto == null) return null;
        String t = texto.trim();
        return t.isEmpty() ? null : t;
    }

    // ===================== Montagem das respostas (em lote) =====================

    private List<TarefaResponse> montar(List<Tarefa> tarefas, boolean detalhe) {
        if (tarefas.isEmpty()) return List.of();
        List<UUID> tarefaIds = tarefas.stream().map(Tarefa::getId).toList();

        Map<UUID, List<UUID>> responsaveisPorTarefa = new HashMap<>();
        for (TarefaResponsavel tr : responsavelRepository.findByTarefaIdIn(tarefaIds)) {
            responsaveisPorTarefa.computeIfAbsent(tr.getTarefaId(), k -> new ArrayList<>()).add(tr.getUsuarioId());
        }

        Map<UUID, List<HistoricoAprovacao>> historicoPorTarefa = new HashMap<>();
        if (detalhe) {
            for (Tarefa t : tarefas) {
                historicoPorTarefa.put(t.getId(), historicoRepository.findByTarefaIdOrderByCriadoEmAsc(t.getId()));
            }
        }

        Set<UUID> usuarioIds = new HashSet<>();
        Set<UUID> segmentoIds = new HashSet<>();
        Set<UUID> equipeIds = new HashSet<>();
        for (Tarefa t : tarefas) {
            usuarioIds.add(t.getCriadaPor());
            segmentoIds.add(t.getSegmentoId());
            equipeIds.add(t.getEquipeId());
        }
        responsaveisPorTarefa.values().forEach(usuarioIds::addAll);
        historicoPorTarefa.values().forEach(list -> list.forEach(h -> usuarioIds.add(h.getAtorId())));

        Map<UUID, String> nomeUsuario = usuarioRepository.findAllById(usuarioIds).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
        Map<UUID, String> nomeSegmento = segmentoRepository.findAllById(segmentoIds).stream()
                .collect(Collectors.toMap(SegmentoServico::getId, SegmentoServico::getNome));
        Map<UUID, String> nomeEquipe = equipeRepository.findAllById(equipeIds).stream()
                .collect(Collectors.toMap(Equipe::getId, Equipe::getNome));

        LocalDate hoje = LocalDate.now();
        return tarefas.stream().map(t -> {
            List<TarefaResponse.Responsavel> responsaveis = responsaveisPorTarefa
                    .getOrDefault(t.getId(), List.of()).stream()
                    .map(uid -> new TarefaResponse.Responsavel(uid, nomeUsuario.get(uid)))
                    .toList();
            List<HistoricoAprovacaoResponse> historico = historicoPorTarefa
                    .getOrDefault(t.getId(), List.of()).stream()
                    .map(h -> new HistoricoAprovacaoResponse(
                            h.getId(), h.getAcao(), h.getAtorId(), nomeUsuario.get(h.getAtorId()),
                            h.getComentario(), h.getCriadoEm()))
                    .toList();
            boolean atrasada = t.getStatus() != StatusTarefa.CONCLUIDA && t.getPrazo().isBefore(hoje);
            return new TarefaResponse(
                    t.getId(), t.getTitulo(), t.getDescricao(),
                    t.getSegmentoId(), nomeSegmento.get(t.getSegmentoId()),
                    t.getEquipeId(), nomeEquipe.get(t.getEquipeId()),
                    t.getCriadaPor(), nomeUsuario.get(t.getCriadaPor()),
                    t.getPrioridade(), t.getStatus(), atrasada,
                    t.getPrazo(), t.getRecorrencia(), t.getObservacoes(),
                    responsaveis, historico,
                    t.getCriadoEm(), t.getAtualizadoEm());
        }).toList();
    }
}
