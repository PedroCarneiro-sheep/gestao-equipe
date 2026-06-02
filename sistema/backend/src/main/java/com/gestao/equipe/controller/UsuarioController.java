package com.gestao.equipe.controller;

import com.gestao.equipe.dto.AlocarMembroRequest;
import com.gestao.equipe.dto.AlterarSenhaRequest;
import com.gestao.equipe.dto.AtualizarUsuarioRequest;
import com.gestao.equipe.dto.CriarUsuarioRequest;
import com.gestao.equipe.dto.UsuarioResponse;
import com.gestao.equipe.service.UsuarioService;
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
 * CRUD de usuarios. A autorizacao grossa fica nos @PreAuthorize por nivel; o
 * escopo fino (quem cria/edita quem) e enforced no {@link UsuarioService}.
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE','LIDER')")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody CriarUsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(request));
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/alocaveis")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','LIDER')")
    public List<UsuarioResponse> alocaveis() {
        return usuarioService.listarAlocaveis();
    }

    @GetMapping("/{id}")
    public UsuarioResponse obter(@PathVariable UUID id) {
        return usuarioService.obter(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','GERENTE')")
    public UsuarioResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarUsuarioRequest request) {
        return usuarioService.atualizar(id, request);
    }

    @PutMapping("/me/senha")
    public ResponseEntity<Void> alterarSenha(@Valid @RequestBody AlterarSenhaRequest request) {
        usuarioService.alterarSenha(request);
        return ResponseEntity.noContent().build();
    }

    /** Aloca/transfere um MEMBRO em uma equipe (ou remove, com equipeId nulo). */
    @PutMapping("/{id}/equipe")
    @PreAuthorize("hasAnyAuthority('ADMINISTRADOR','LIDER')")
    public UsuarioResponse alocarEmEquipe(@PathVariable UUID id, @RequestBody AlocarMembroRequest request) {
        return usuarioService.alocarEmEquipe(id, request.equipeId());
    }
}
