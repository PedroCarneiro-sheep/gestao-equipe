package com.gestao.equipe.service;

import com.gestao.equipe.entity.Tarefa;
import com.gestao.equipe.enums.StatusTarefa;
import com.gestao.equipe.repository.TarefaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Identifica tarefas com prazo vencendo em 2 dias (RN-06.1), nao concluidas.
 * O envio da notificacao (membro + lider) sera ligado na Fase 7; por ora apenas
 * loga e retorna a contagem (util para o trigger manual de teste).
 */
@Service
public class MonitorPrazoProximo {

    private static final Logger log = LoggerFactory.getLogger(MonitorPrazoProximo.class);

    private static final int DIAS_ANTECEDENCIA = 2;

    private final TarefaRepository tarefaRepository;

    public MonitorPrazoProximo(TarefaRepository tarefaRepository) {
        this.tarefaRepository = tarefaRepository;
    }

    @Transactional(readOnly = true)
    public int verificarParaTenantAtual(LocalDate hoje) {
        LocalDate alvo = hoje.plusDays(DIAS_ANTECEDENCIA);
        List<Tarefa> proximas = tarefaRepository.findByPrazoAndStatusNot(alvo, StatusTarefa.CONCLUIDA);
        if (!proximas.isEmpty()) {
            log.info("Monitor prazo proximo: {} tarefa(s) vencem em {} dias (Fase 7 notifica)",
                    proximas.size(), DIAS_ANTECEDENCIA);
        }
        return proximas.size();
    }
}
