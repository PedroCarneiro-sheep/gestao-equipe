package com.gestao.equipe.config;

import com.gestao.equipe.service.TenantMigrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * No boot: migra o master e depois reaplica migracoes tenant em todas as orgs
 * ativas (idempotente — Flyway pula o que ja rodou). Como ddl-auto=none, o
 * Hibernate nao toca no schema; o Flyway e o dono.
 */
@Component
@Order(0)
public class FlywayMultiTenantConfig implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FlywayMultiTenantConfig.class);

    private final TenantMigrationService migrationService;

    public FlywayMultiTenantConfig(TenantMigrationService migrationService) {
        this.migrationService = migrationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Iniciando migracoes Flyway (master + tenants ativos)");
        migrationService.migrateMaster();
        migrationService.migrateAllActiveTenants();
        log.info("Migracoes Flyway concluidas");
    }
}
