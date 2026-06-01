package com.gestao.equipe.security;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

/**
 * Diz ao Hibernate qual tenant usar na sessao atual, lendo do {@link TenantContext}.
 * Quando nao ha tenant (onboarding, scheduler, rota global) resolve para
 * {@code public}, onde moram as tabelas master.
 */
@Component
public class CurrentTenantIdentifierResolverImpl implements CurrentTenantIdentifierResolver<String> {

    @Override
    public String resolveCurrentTenantIdentifier() {
        String tenant = TenantContext.get();
        return (tenant != null && !tenant.isBlank()) ? tenant : TenantContext.DEFAULT_TENANT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }
}
