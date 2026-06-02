package com.gestao.equipe.service;

import com.gestao.equipe.dto.AtualizarDepartamentoRequest;
import com.gestao.equipe.dto.CriarDepartamentoRequest;
import com.gestao.equipe.dto.DepartamentoResponse;
import com.gestao.equipe.entity.Departamento;
import com.gestao.equipe.repository.DepartamentoRepository;
import com.gestao.equipe.repository.EquipeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * CRUD de departamentos (agrupamento opcional de equipes). Gerenciado pelo
 * ADMINISTRADOR. Exclusao e logica (ativo=false), nunca fisica.
 */
@Service
public class DepartamentoService {

    private final DepartamentoRepository departamentoRepository;
    private final EquipeRepository equipeRepository;

    public DepartamentoService(DepartamentoRepository departamentoRepository,
                               EquipeRepository equipeRepository) {
        this.departamentoRepository = departamentoRepository;
        this.equipeRepository = equipeRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartamentoResponse> listar() {
        return departamentoRepository.findAllByOrderByNomeAsc().stream()
                .map(DepartamentoResponse::from).toList();
    }

    @Transactional
    public DepartamentoResponse criar(CriarDepartamentoRequest req) {
        String nome = req.nome().trim();
        if (departamentoRepository.existsByNomeIgnoreCase(nome)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Departamento ja existe: " + nome);
        }
        Departamento d = new Departamento();
        d.setNome(nome);
        d.setAtivo(true);
        return DepartamentoResponse.from(departamentoRepository.save(d));
    }

    @Transactional
    public DepartamentoResponse atualizar(UUID id, AtualizarDepartamentoRequest req) {
        Departamento d = buscar(id);
        if (d.isAtivo() && !req.ativo() && equipeRepository.existsByDepartamentoIdAndAtivoTrue(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nao e possivel desativar: ha equipes ativas neste departamento");
        }
        d.setNome(req.nome().trim());
        d.setAtivo(req.ativo());
        return DepartamentoResponse.from(departamentoRepository.save(d));
    }

    private Departamento buscar(UUID id) {
        return departamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Departamento nao encontrado"));
    }
}
