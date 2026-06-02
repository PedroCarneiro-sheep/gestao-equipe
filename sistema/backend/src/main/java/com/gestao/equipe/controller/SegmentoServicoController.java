package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AtualizarSegmentoRequest;
import com.gestao.equipe.dto.CriarSegmentoRequest;
import com.gestao.equipe.dto.SegmentoResponse;
import com.gestao.equipe.service.SegmentoServicoService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * CRUD de segmentos de servico. Escrita restrita ao ADMINISTRADOR; leitura
 * liberada a ADMIN/GERENTE/LIDER (lider usara segmentos ao criar tarefas na Fase 4).
 */
@RestController
@RequestMapping("/api/segmentos-servico")
public class SegmentoServicoController {

    private final SegmentoServicoService segmentoService;

    public SegmentoServicoController(SegmentoServicoService segmentoService) {
        this.segmentoService = segmentoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public List<SegmentoResponse> listar() {
        return segmentoService.listar();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public ResponseEntity<SegmentoResponse> criar(@Valid @RequestBody CriarSegmentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(segmentoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public SegmentoResponse atualizar(@PathVariable UUID id,
                                      @Valid @RequestBody AtualizarSegmentoRequest request) {
        return segmentoService.atualizar(id, request);
    }
}
