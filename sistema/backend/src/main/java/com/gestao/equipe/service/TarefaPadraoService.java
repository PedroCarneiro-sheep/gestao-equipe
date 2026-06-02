package com.gestao.equipe.service;

import com.gestao.equipe.dto.AtualizarTarefaPadraoRequest;
import com.gestao.equipe.dto.CriarTarefaPadraoRequest;
import com.gestao.equipe.dto.TarefaPadraoResponse;
import com.gestao.equipe.entity.TarefaPadrao;
import com.gestao.equipe.enums.Periodicidade;
import com.gestao.equipe.repository.SegmentoServicoRepository;
import com.gestao.equipe.repository.TarefaPadraoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * CRUD de tarefas padrao (templates de recorrencia por segmento). Gerenciado
 * pelo ADMINISTRADOR. A geracao automatica a partir destes templates vem na
 * Fase 5. {@code diaReferencia} e validado conforme a periodicidade.
 */
@Service
public class TarefaPadraoService {

    private final TarefaPadraoRepository tarefaPadraoRepository;
    private final SegmentoServicoRepository segmentoRepository;

    public TarefaPadraoService(TarefaPadraoRepository tarefaPadraoRepository,
                               SegmentoServicoRepository segmentoRepository) {
        this.tarefaPadraoRepository = tarefaPadraoRepository;
        this.segmentoRepository = segmentoRepository;
    }

    @Transactional(readOnly = true)
    public List<TarefaPadraoResponse> listar(UUID segmentoId) {
        List<TarefaPadrao> tarefas = (segmentoId == null)
                ? tarefaPadraoRepository.findAllByOrderByTituloAsc()
                : tarefaPadraoRepository.findBySegmentoIdOrderByTituloAsc(segmentoId);
        return tarefas.stream().map(TarefaPadraoResponse::from).toList();
    }

    @Transactional
    public TarefaPadraoResponse criar(CriarTarefaPadraoRequest req) {
        if (!segmentoRepository.existsById(req.segmentoId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Segmento inexistente");
        }
        validarDiaReferencia(req.periodicidade(), req.diaReferencia());

        TarefaPadrao t = new TarefaPadrao();
        t.setSegmentoId(req.segmentoId());
        t.setTitulo(req.titulo().trim());
        t.setDescricao(normalizar(req.descricao()));
        t.setPeriodicidade(req.periodicidade());
        t.setDiaReferencia(req.periodicidade() == Periodicidade.SOB_DEMANDA ? null : req.diaReferencia());
        t.setAtivo(true);
        return TarefaPadraoResponse.from(tarefaPadraoRepository.save(t));
    }

    @Transactional
    public TarefaPadraoResponse atualizar(UUID id, AtualizarTarefaPadraoRequest req) {
        TarefaPadrao t = buscar(id);
        validarDiaReferencia(req.periodicidade(), req.diaReferencia());
        t.setTitulo(req.titulo().trim());
        t.setDescricao(normalizar(req.descricao()));
        t.setPeriodicidade(req.periodicidade());
        t.setDiaReferencia(req.periodicidade() == Periodicidade.SOB_DEMANDA ? null : req.diaReferencia());
        t.setAtivo(req.ativo());
        return TarefaPadraoResponse.from(tarefaPadraoRepository.save(t));
    }

    /** Mensal: 1-31; Anual: 1-365; Sob demanda: ignora (nao exige dia). */
    private static void validarDiaReferencia(Periodicidade periodicidade, Integer dia) {
        switch (periodicidade) {
            case MENSAL -> {
                if (dia == null || dia < 1 || dia > 31) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Para periodicidade MENSAL, diaReferencia deve estar entre 1 e 31");
                }
            }
            case ANUAL -> {
                if (dia == null || dia < 1 || dia > 365) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Para periodicidade ANUAL, diaReferencia deve estar entre 1 e 365");
                }
            }
            case SOB_DEMANDA -> { /* sem dia de referencia */ }
        }
    }

    private static String normalizar(String texto) {
        if (texto == null) return null;
        String t = texto.trim();
        return t.isEmpty() ? null : t;
    }

    private TarefaPadrao buscar(UUID id) {
        return tarefaPadraoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa padrao nao encontrada"));
    }
}
