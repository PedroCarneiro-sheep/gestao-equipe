package com.gestao.equipe.config;

import com.gestao.equipe.security.CurrentTenantIdentifierResolverImpl;
import com.gestao.equipe.security.MultiTenantConnectionProviderImpl;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Injeta as instancias geridas pelo Spring (com DataSource autowired) nas
 * propriedades do Hibernate. Preferivel a declarar nomes de classe no
 * application.yml, que faria o Hibernate instanciar sem acesso ao contexto Spring.
 */
@Configuration
public class HibernateMultiTenantConfig implements HibernatePropertiesCustomizer {

    private final MultiTenantConnectionProviderImpl connectionProvider;
    private final CurrentTenantIdentifierResolverImpl tenantResolver;

    public HibernateMultiTenantConfig(MultiTenantConnectionProviderImpl connectionProvider,
                                      CurrentTenantIdentifierResolverImpl tenantResolver) {
        this.connectionProvider = connectionProvider;
        this.tenantResolver = tenantResolver;
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put(AvailableSettings.MULTI_TENANT_CONNECTION_PROVIDER, connectionProvider);
        hibernateProperties.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, tenantResolver);
    }
}
