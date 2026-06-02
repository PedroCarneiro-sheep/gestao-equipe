package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AtribuirResponsaveisRequest;
import com.gestao.equipe.dto.AtualizarTarefaRequest;
import com.gestao.equipe.dto.CriarTarefaRequest;
import com.gestao.equipe.dto.ReprovarRequest;
import com.gestao.equipe.dto.TarefaResponse;
import com.gestao.equipe.enums.StatusTarefa;
import com.gestao.equipe.service.TarefaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Tarefas: CRUD, atribuicao de responsaveis e transicoes da estado-maquina.
 * Autorizacao grossa por @PreAuthorize; o escopo fino (equipe, responsavel,
 * lider da equipe) e enforced no {@link TarefaService}.
 */
@RestController
@RequestMapping("/api/tarefas")
public class TarefaController {

    private final TarefaService tarefaService;

    public TarefaController(TarefaService tarefaService) {
        this.tarefaService = tarefaService;
    }

    @GetMapping
    public List<TarefaResponse> listar(@RequestParam(required = false) StatusTarefa status,
                                       @RequestParam(required = false) UUID equipeId) {
        return tarefaService.listar(status, equipeId);
    }

    @GetMapping("/{id}")
    public TarefaResponse obter(@PathVariable UUID id) {
        return tarefaService.obter(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public ResponseEntity<TarefaResponse> criar(@Valid @RequestBody CriarTarefaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarefaService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public TarefaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarTarefaRequest request) {
        return tarefaService.atualizar(id, request);
    }

    @PutMapping("/{id}/responsaveis")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','LIDER')")
    public TarefaResponse atribuirResponsaveis(@PathVariable UUID id,
                                               @Valid @RequestBody AtribuirResponsaveisRequest request) {
        return tarefaService.atribuirResponsaveis(id, request);
    }

    // ----- Estado-maquina: acoes do membro responsavel -----

    @PostMapping("/{id}/iniciar")
    public TarefaResponse iniciar(@PathVariable UUID id) {
        return tarefaService.iniciar(id);
    }

    @PostMapping("/{id}/enviar")
    public TarefaResponse enviar(@PathVariable UUID id) {
        return tarefaService.enviar(id);
    }

    @PostMapping("/{id}/retomar")
    public TarefaResponse retomar(@PathVariable UUID id) {
        return tarefaService.retomar(id);
    }

    // ----- Estado-maquina: acoes do lider/admin -----

    @PostMapping("/{id}/aprovar")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','LIDER')")
    public TarefaResponse aprovar(@PathVariable UUID id) {
        return tarefaService.aprovar(id);
    }

    @PostMapping("/{id}/reprovar")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','LIDER')")
    public TarefaResponse reprovar(@PathVariable UUID id, @Valid @RequestBody ReprovarRequest request) {
        return tarefaService.reprovar(id, request.comentario());
    }
}
