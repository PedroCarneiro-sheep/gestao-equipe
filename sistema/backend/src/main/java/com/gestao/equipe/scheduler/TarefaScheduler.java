package com.gestao.equipe.scheduler;

import com.gestao.equipe.service.GeradorTarefasRecorrentes;
import com.gestao.equipe.service.MonitorAtraso;
import com.gestao.equipe.service.MonitorPrazoProximo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Crons do dominio, iterando tenant a tenant via {@link TenantTaskRunner}. Os
 * metodos de negocio sao @Transactional em beans separados (o TenantContext ja
 * esta setado quando a transacao abre, entao o search_path resolve o schema).
 */
@Component
public class TarefaScheduler {

    private static final Logger log = LoggerFactory.getLogger(TarefaScheduler.class);

    private final TenantTaskRunner tenantTaskRunner;
    private final GeradorTarefasRecorrentes gerador;
    private final MonitorAtraso monitorAtraso;
    private final MonitorPrazoProximo monitorPrazoProximo;

    public TarefaScheduler(TenantTaskRunner tenantTaskRunner,
                           GeradorTarefasRecorrentes gerador,
                           MonitorAtraso monitorAtraso,
                           MonitorPrazoProximo monitorPrazoProximo) {
        this.tenantTaskRunner = tenantTaskRunner;
        this.gerador = gerador;
        this.monitorAtraso = monitorAtraso;
        this.monitorPrazoProximo = monitorPrazoProximo;
    }

    /** 02:00 do 1o dia de cada mes: gera recorrentes mensais. */
    @Scheduled(cron = "0 0 2 1 * ?")
    public void gerarMensais() {
        log.info("[cron] Geracao mensal de tarefas recorrentes");
        tenantTaskRunner.paraCadaTenantAtivo(org -> gerador.gerarParaTenantAtual(LocalDate.now()));
    }

    /** 03:00 todo dia: gera anuais (30 dias antes), marca atrasadas e checa prazos. */
    @Scheduled(cron = "0 0 3 * * ?")
    public void rotinaDiaria() {
        LocalDate hoje = LocalDate.now();
        log.info("[cron] Rotina diaria (geracao + atraso + prazo proximo)");
        tenantTaskRunner.paraCadaTenantAtivo(org -> {
            gerador.gerarParaTenantAtual(hoje);
            monitorAtraso.marcarParaTenantAtual(hoje);
            monitorPrazoProximo.verificarParaTenantAtual(hoje);
        });
    }
}
