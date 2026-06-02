package com.gestao.equipe.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga os jobs agendados (@Scheduled) e a execucao assincrona (@Async, usada
 * para email na Fase 7). O pool async vem de spring.task.execution no yml.
 */
@Configuration
@EnableScheduling
@EnableAsync
public class SchedulingConfig {
}
