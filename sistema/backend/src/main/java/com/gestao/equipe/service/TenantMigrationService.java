package com.gestao.equipe.service;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.List;

/**
 * Roda Flyway com dois conjuntos de migracoes separados:
 *  - master ({@code db/migration/master}) no schema {@code public}
 *  - tenant ({@code db/migration/tenant}) em cada schema {@code tenant_<slug>}
 *
 * O Flyway autoconfig do Spring fica desligado ({@code spring.flyway.enabled=false}).
 */
@Service
public class TenantMigrationService {

    private static final Logger log = LoggerFactory.getLogger(TenantMigrationService.class);

    private static final String MASTER_SCHEMA = "public";
    private static final String MASTER_LOCATION = "classpath:db/migration/master";
    private static final String TENANT_LOCATION = "classpath:db/migration/tenant";

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public TenantMigrationService(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Aplica as migracoes master no schema public. */
    public void migrateMaster() {
        log.info("Flyway master: migrando schema '{}'", MASTER_SCHEMA);
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(MASTER_SCHEMA)
                .defaultSchema(MASTER_SCHEMA)
                .locations(MASTER_LOCATION)
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }

    /** Cria (se preciso) e migra o schema de um tenant especifico. */
    public void migrateTenant(String schema) {
        log.info("Flyway tenant: migrando schema '{}'", schema);
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(schema)
                .defaultSchema(schema)
                .locations(TENANT_LOCATION)
                .createSchemas(true)
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }

    /** Reaplica as migracoes tenant em todas as organizacoes ativas (deploy de feature). */
    public void migrateAllActiveTenants() {
        List<String> schemas = jdbcTemplate.queryForList(
                "SELECT schema_name FROM public.organizacoes WHERE ativo = TRUE", String.class);
        log.info("Flyway tenant: {} organizacao(oes) ativa(s) para migrar", schemas.size());
        for (String schema : schemas) {
            migrateTenant(schema);
        }
    }

    /** Remove o schema de um tenant (usado em rollback de onboarding com falha). */
    public void dropTenantSchema(String schema) {
        log.warn("Removendo schema '{}'", schema);
        jdbcTemplate.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
    }
}
