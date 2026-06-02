package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AtualizarTarefaPadraoRequest;
import com.gestao.equipe.dto.CriarTarefaPadraoRequest;
import com.gestao.equipe.dto.TarefaPadraoResponse;
import com.gestao.equipe.service.TarefaPadraoService;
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
 * CRUD de tarefas padrao (templates de recorrencia). Escrita restrita ao
 * ADMINISTRADOR; leitura liberada a ADMIN/GERENTE/LIDER.
 */
@RestController
@RequestMapping("/api/tarefas-padrao")
public class TarefaPadraoController {

    private final TarefaPadraoService tarefaPadraoService;

    public TarefaPadraoController(TarefaPadraoService tarefaPadraoService) {
        this.tarefaPadraoService = tarefaPadraoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public List<TarefaPadraoResponse> listar(@RequestParam(required = false) UUID segmentoId) {
        return tarefaPadraoService.listar(segmentoId);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public ResponseEntity<TarefaPadraoResponse> criar(@Valid @RequestBody CriarTarefaPadraoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarefaPadraoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public TarefaPadraoResponse atualizar(@PathVariable UUID id,
                                          @Valid @RequestBody AtualizarTarefaPadraoRequest request) {
        return tarefaPadraoService.atualizar(id, request);
    }
}
