package com.gestao.equipe.controller;

import com.gestao.equipe.dto.CriarOrganizacaoRequest;
import com.gestao.equipe.dto.OrganizacaoResponse;
import com.gestao.equipe.entity.Organizacao;
import com.gestao.equipe.repository.OrganizacaoRepository;
import com.gestao.equipe.service.OrganizacaoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Onboarding/listagem de organizacoes — operacao cross-tenant do SUPERADMIN_GLOBAL.
 *
 * Enquanto o auth completo (Fase 2) nao existe, este endpoint e protegido por um
 * token de bootstrap no header {@code X-Admin-Token}, configurado via
 * {@code ADMIN_BOOTSTRAP_TOKEN}. Se o token nao estiver configurado, o endpoint
 * fica desabilitado (503).
 */
@RestController
@RequestMapping("/api/admin/organizacoes")
public class AdminOrganizacaoController {

    private final OrganizacaoService organizacaoService;
    private final OrganizacaoRepository organizacaoRepository;
    private final String bootstrapToken;

    public AdminOrganizacaoController(OrganizacaoService organizacaoService,
                                      OrganizacaoRepository organizacaoRepository,
                                      @Value("${app.admin.bootstrap-token:}") String bootstrapToken) {
        this.organizacaoService = organizacaoService;
        this.organizacaoRepository = organizacaoRepository;
        this.bootstrapToken = bootstrapToken;
    }

    @PostMapping
    public ResponseEntity<OrganizacaoResponse> criar(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody CriarOrganizacaoRequest request) {
        autorizar(token);
        Organizacao org = organizacaoService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(OrganizacaoResponse.from(org));
    }

    @GetMapping
    public List<OrganizacaoResponse> listar(
            @RequestHeader(value = "X-Admin-Token", required = false) String token) {
        autorizar(token);
        return organizacaoRepository.findAll().stream()
                .map(OrganizacaoResponse::from)
                .toList();
    }

    private void autorizar(String token) {
        if (!StringUtils.hasText(bootstrapToken)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Onboarding desabilitado: configure ADMIN_BOOTSTRAP_TOKEN");
        }
        if (!bootstrapToken.equals(token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Token de admin invalido");
        }
    }
}
