package com.gestao.equipe.controller;

import com.gestao.equipe.dto.JobResultResponse;
import com.gestao.equipe.service.GeradorTarefasRecorrentes;
import com.gestao.equipe.service.MonitorAtraso;
import com.gestao.equipe.service.MonitorPrazoProximo;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Disparo manual dos jobs da Fase 5, restrito ao ADMINISTRADOR e rodando apenas
 * no tenant atual (resolvido pelo subdominio). Util para testar/verificar sem
 * esperar o horario do cron.
 */
@RestController
@RequestMapping("/api/admin/jobs")
@PreAuthorize("hasAuthority('ADMINISTRADOR')")
public class AdminJobController {

    private final GeradorTarefasRecorrentes gerador;
    private final MonitorAtraso monitorAtraso;
    private final MonitorPrazoProximo monitorPrazoProximo;

    public AdminJobController(GeradorTarefasRecorrentes gerador,
                             MonitorAtraso monitorAtraso,
                             MonitorPrazoProximo monitorPrazoProximo) {
        this.gerador = gerador;
        this.monitorAtraso = monitorAtraso;
        this.monitorPrazoProximo = monitorPrazoProximo;
    }

    @PostMapping("/gerar-recorrentes")
    public JobResultResponse gerarRecorrentes() {
        return new JobResultResponse("geradas", gerador.gerarParaTenantAtual(LocalDate.now()));
    }

    @PostMapping("/marcar-atrasadas")
    public JobResultResponse marcarAtrasadas() {
        return new JobResultResponse("marcadas", monitorAtraso.marcarParaTenantAtual(LocalDate.now()));
    }

    @PostMapping("/verificar-prazo-proximo")
    public JobResultResponse verificarPrazoProximo() {
        return new JobResultResponse("prazoProximo", monitorPrazoProximo.verificarParaTenantAtual(LocalDate.now()));
    }
}
