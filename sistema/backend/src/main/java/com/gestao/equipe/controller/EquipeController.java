package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AtualizarEquipeRequest;
import com.gestao.equipe.dto.CriarEquipeRequest;
import com.gestao.equipe.dto.EquipeResponse;
import com.gestao.equipe.service.EquipeService;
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
 * CRUD de equipes. Leitura escopada por nivel (admin: todas; gerente: as que
 * supervisiona; lider: as que lidera). Escrita por GERENTE/ADMIN, com escopo fino
 * no {@link EquipeService}.
 */
@RestController
@RequestMapping("/api/equipes")
public class EquipeController {

    private final EquipeService equipeService;

    public EquipeController(EquipeService equipeService) {
        this.equipeService = equipeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public List<EquipeResponse> listar() {
        return equipeService.listar();
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE')")
    public ResponseEntity<EquipeResponse> criar(@Valid @RequestBody CriarEquipeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipeService.criar(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE')")
    public EquipeResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarEquipeRequest request) {
        return equipeService.atualizar(id, request);
    }
}
