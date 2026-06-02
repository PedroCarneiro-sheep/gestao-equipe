package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AtualizarDepartamentoRequest;
import com.gestao.equipe.dto.CriarDepartamentoRequest;
import com.gestao.equipe.dto.DepartamentoResponse;
import com.gestao.equipe.service.DepartamentoService;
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
 * CRUD de departamentos. Escrita restrita ao ADMINISTRADOR; leitura liberada a
 * ADMIN/GERENTE (gerente precisa do dropdown ao criar equipes).
 */
@RestController
@RequestMapping("/api/departamentos")
public class DepartamentoController {

    private final DepartamentoService departamentoService;

    public DepartamentoController(DepartamentoService departamentoService) {
        this.departamentoService = departamentoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE')")
    public List<DepartamentoResponse> listar() {
        return departamentoService.listar();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public ResponseEntity<DepartamentoResponse> criar(@Valid @RequestBody CriarDepartamentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departamentoService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMINISTRADOR')")
    public DepartamentoResponse atualizar(@PathVariable UUID id,
                                          @Valid @RequestBody AtualizarDepartamentoRequest request) {
        return departamentoService.atualizar(id, request);
    }
}
