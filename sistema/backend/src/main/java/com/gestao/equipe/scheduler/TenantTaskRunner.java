package com.gestao.equipe.scheduler;

import com.gestao.equipe.entity.Organizacao;
import com.gestao.equipe.repository.OrganizacaoRepository;
import com.gestao.equipe.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * Executa um job para cada organizacao ativa, setando o {@link TenantContext}
 * (search_path) antes e limpando depois. Um tenant que falha nao interrompe os
 * demais. A query de organizacoes mora no schema public (entidade com
 * schema explicito), entao independe do contexto atual.
 */
@Component
public class TenantTaskRunner {

    private static final Logger log = LoggerFactory.getLogger(TenantTaskRunner.class);

    private final OrganizacaoRepository organizacaoRepository;

    public TenantTaskRunner(OrganizacaoRepository organizacaoRepository) {
        this.organizacaoRepository = organizacaoRepository;
    }

    public void paraCadaTenantAtivo(Consumer<Organizacao> acao) {
        List<Organizacao> ativas = organizacaoRepository.findByAtivoTrue();
        log.debug("Executando job para {} tenant(s) ativo(s)", ativas.size());
        for (Organizacao org : ativas) {
            try {
                TenantContext.set(org.getSchemaName());
                acao.accept(org);
            } catch (Exception e) {
                log.error("Job falhou para tenant {}: {}", org.getSchemaName(), e.getMessage(), e);
            } finally {
                TenantContext.clear();
            }
        }
    }
}
