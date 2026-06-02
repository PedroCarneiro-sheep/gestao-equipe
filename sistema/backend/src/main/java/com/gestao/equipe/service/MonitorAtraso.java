package com.gestao.equipe.service;

import com.gestao.equipe.enums.StatusTarefa;
import com.gestao.equipe.repository.TarefaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Atualiza a flag persistida {@code atrasada} (overlay): marca tarefas vencidas
 * nao concluidas e limpa a flag das que foram concluidas. A notificacao diaria de
 * atraso (RN-06.2) sera disparada na Fase 7. Retorna quantas foram marcadas.
 */
@Service
public class MonitorAtraso {

    private static final Logger log = LoggerFactory.getLogger(MonitorAtraso.class);

    private final TarefaRepository tarefaRepository;

    public MonitorAtraso(TarefaRepository tarefaRepository) {
        this.tarefaRepository = tarefaRepository;
    }

    @Transactional
    public int marcarParaTenantAtual(LocalDate hoje) {
        int marcadas = tarefaRepository.marcarAtrasadas(hoje, StatusTarefa.CONCLUIDA);
        int limpas = tarefaRepository.limparAtrasadaDeConcluidas(StatusTarefa.CONCLUIDA);
        if (marcadas > 0 || limpas > 0) {
            log.info("Monitor atraso: {} marcada(s) atrasada(s), {} limpa(s)", marcadas, limpas);
        }
        return marcadas;
    }
}
