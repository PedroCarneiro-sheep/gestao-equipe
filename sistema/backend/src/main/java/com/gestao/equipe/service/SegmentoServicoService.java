package com.gestao.equipe.service;

import com.gestao.equipe.dto.AtualizarSegmentoRequest;
import com.gestao.equipe.dto.CriarSegmentoRequest;
import com.gestao.equipe.dto.SegmentoResponse;
import com.gestao.equipe.entity.SegmentoServico;
import com.gestao.equipe.repository.SegmentoServicoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * CRUD de segmentos de servico (DP, Contabil, Fiscal, Juridico, custom).
 * Gerenciado pelo ADMINISTRADOR. Exclusao logica (ativo=false).
 */
@Service
public class SegmentoServicoService {

    private final SegmentoServicoRepository segmentoRepository;

    public SegmentoServicoService(SegmentoServicoRepository segmentoRepository) {
        this.segmentoRepository = segmentoRepository;
    }

    @Transactional(readOnly = true)
    public List<SegmentoResponse> listar() {
        return segmentoRepository.findAllByOrderByNomeAsc().stream()
                .map(SegmentoResponse::from).toList();
    }

    @Transactional
    public SegmentoResponse criar(CriarSegmentoRequest req) {
        String nome = req.nome().trim();
        if (segmentoRepository.existsByNomeIgnoreCase(nome)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Segmento ja existe: " + nome);
        }
        SegmentoServico s = new SegmentoServico();
        s.setNome(nome);
        s.setDescricao(normalizar(req.descricao()));
        s.setAtivo(true);
        return SegmentoResponse.from(segmentoRepository.save(s));
    }

    @Transactional
    public SegmentoResponse atualizar(UUID id, AtualizarSegmentoRequest req) {
        SegmentoServico s = buscar(id);
        s.setNome(req.nome().trim());
        s.setDescricao(normalizar(req.descricao()));
        s.setAtivo(req.ativo());
        return SegmentoResponse.from(segmentoRepository.save(s));
    }

    private static String normalizar(String texto) {
        if (texto == null) return null;
        String t = texto.trim();
        return t.isEmpty() ? null : t;
    }

    private SegmentoServico buscar(UUID id) {
        return segmentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Segmento nao encontrado"));
    }
}
