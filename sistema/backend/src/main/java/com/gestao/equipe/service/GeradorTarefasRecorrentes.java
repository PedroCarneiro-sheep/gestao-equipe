package com.gestao.equipe.service;

import com.gestao.equipe.entity.Tarefa;
import com.gestao.equipe.entity.TarefaResponsavel;
import com.gestao.equipe.enums.Recorrencia;
import com.gestao.equipe.enums.StatusTarefa;
import com.gestao.equipe.repository.TarefaRepository;
import com.gestao.equipe.repository.TarefaResponsavelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gera a proxima ocorrencia de tarefas recorrentes (decisao Fase 5: recorrencia
 * POR TAREFA, sem template). Cada "serie" (equipe + titulo + recorrencia) gera a
 * proxima ocorrencia a partir da sua ocorrencia mais recente:
 *  - MENSAL: prazo + 1 mes, quando o periodo corrente ja chegou (hoje >= prazo base);
 *  - ANUAL:  prazo + 1 ano, a partir de 30 dias antes do vencimento (RF-07).
 *
 * Idempotente: nao recria se ja existe ocorrencia da serie para aquele prazo
 * (seguro rodar varias vezes / no cron mensal e no diario).
 */
@Service
public class GeradorTarefasRecorrentes {

    private static final Logger log = LoggerFactory.getLogger(GeradorTarefasRecorrentes.class);

    private final TarefaRepository tarefaRepository;
    private final TarefaResponsavelRepository responsavelRepository;

    public GeradorTarefasRecorrentes(TarefaRepository tarefaRepository,
                                     TarefaResponsavelRepository responsavelRepository) {
        this.tarefaRepository = tarefaRepository;
        this.responsavelRepository = responsavelRepository;
    }

    @Transactional
    public int gerarParaTenantAtual(LocalDate hoje) {
        List<Tarefa> recorrentes = tarefaRepository.findByRecorrenciaIn(
                List.of(Recorrencia.MENSAL, Recorrencia.ANUAL));

        // Ocorrencia mais recente de cada serie (so a ultima gera a proxima).
        Map<String, Tarefa> maisRecentePorSerie = new HashMap<>();
        for (Tarefa t : recorrentes) {
            String serie = serie(t);
            Tarefa atual = maisRecentePorSerie.get(serie);
            if (atual == null || t.getPrazo().isAfter(atual.getPrazo())) {
                maisRecentePorSerie.put(serie, t);
            }
        }

        int criadas = 0;
        for (Tarefa base : maisRecentePorSerie.values()) {
            LocalDate proximo = base.getRecorrencia() == Recorrencia.MENSAL
                    ? base.getPrazo().plusMonths(1)
                    : base.getPrazo().plusYears(1);

            boolean dentroDaJanela = base.getRecorrencia() == Recorrencia.MENSAL
                    ? !hoje.isBefore(base.getPrazo())            // periodo corrente chegou
                    : !hoje.isBefore(proximo.minusDays(30));     // anuais: 30 dias antes (RF-07)
            if (!dentroDaJanela) {
                continue;
            }

            boolean jaExiste = tarefaRepository.existsByEquipeIdAndTituloAndRecorrenciaAndPrazo(
                    base.getEquipeId(), base.getTitulo(), base.getRecorrencia(), proximo);
            if (jaExiste) {
                continue;
            }

            Tarefa nova = clonar(base, proximo);
            nova = tarefaRepository.save(nova);
            for (TarefaResponsavel r : responsavelRepository.findByTarefaId(base.getId())) {
                responsavelRepository.save(new TarefaResponsavel(nova.getId(), r.getUsuarioId()));
            }
            criadas++;
            log.info("Tarefa recorrente gerada: '{}' (equipe={}) prazo {}",
                    nova.getTitulo(), nova.getEquipeId(), proximo);
        }
        return criadas;
    }

    private static String serie(Tarefa t) {
        return t.getEquipeId() + "|" + t.getTitulo() + "|" + t.getRecorrencia();
    }

    private static Tarefa clonar(Tarefa base, LocalDate prazo) {
        Tarefa nova = new Tarefa();
        nova.setTitulo(base.getTitulo());
        nova.setDescricao(base.getDescricao());
        nova.setSegmentoId(base.getSegmentoId());
        nova.setTarefaPadraoId(base.getTarefaPadraoId());
        nova.setEquipeId(base.getEquipeId());
        nova.setCriadaPor(base.getCriadaPor());
        nova.setPrioridade(base.getPrioridade());
        nova.setStatus(StatusTarefa.PENDENTE);
        nova.setAtrasada(false);
        nova.setPrazo(prazo);
        nova.setRecorrencia(base.getRecorrencia());
        nova.setObservacoes(base.getObservacoes());
        return nova;
    }
}
