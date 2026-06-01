package com.gestao.equipe.controller;

import com.gestao.equipe.security.TenantContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Endpoint de saude / diagnostico. Util na Fase 1 pra confirmar que o subdominio
 * foi resolvido no tenant certo: {@code acme.localhost:8080/api/ping} devolve o
 * schema "tenant_acme".
 */
@RestController
@RequestMapping("/api/ping")
public class PingController {

    @GetMapping
    public Map<String, Object> ping() {
        return Map.of(
                "status", "ok",
                "tenant", TenantContext.get(),
                "timestamp", Instant.now().toString());
    }
}
