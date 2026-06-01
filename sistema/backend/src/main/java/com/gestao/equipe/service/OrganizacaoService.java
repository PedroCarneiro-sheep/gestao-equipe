package com.gestao.equipe.service;

import com.gestao.equipe.dto.CriarOrganizacaoRequest;
import com.gestao.equipe.entity.Organizacao;
import com.gestao.equipe.entity.UsuarioDiretorio;
import com.gestao.equipe.enums.NivelHierarquico;
import com.gestao.equipe.repository.OrganizacaoRepository;
import com.gestao.equipe.repository.UsuarioDiretorioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Onboarding de uma nova organizacao (tenant):
 *  1. valida slug (formato + reservados + unicidade)
 *  2. grava a org no master
 *  3. cria o schema tenant_&lt;slug&gt; e roda as migracoes tenant
 *  4. cria o primeiro Administrador dentro do schema novo
 *  5. registra o email no diretorio global
 *
 * Em caso de falha apos a criacao do schema, desfaz tudo (drop schema + delete master).
 */
@Service
public class OrganizacaoService {

    private static final Logger log = LoggerFactory.getLogger(OrganizacaoService.class);

    private final OrganizacaoRepository organizacaoRepository;
    private final UsuarioDiretorioRepository usuarioDiretorioRepository;
    private final TenantMigrationService migrationService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final String schemaPrefix;
    private final Set<String> reservedSlugs;

    public OrganizacaoService(OrganizacaoRepository organizacaoRepository,
                              UsuarioDiretorioRepository usuarioDiretorioRepository,
                              TenantMigrationService migrationService,
                              JdbcTemplate jdbcTemplate,
                              PasswordEncoder passwordEncoder,
                              @Value("${app.tenant.schema-prefix:tenant_}") String schemaPrefix,
                              @Value("${app.tenant.reserved-slugs:}") String reservedSlugsCsv) {
        this.organizacaoRepository = organizacaoRepository;
        this.usuarioDiretorioRepository = usuarioDiretorioRepository;
        this.migrationService = migrationService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.schemaPrefix = schemaPrefix;
        this.reservedSlugs = Arrays.stream(reservedSlugsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public Organizacao criar(CriarOrganizacaoRequest req) {
        String slug = req.slug().toLowerCase().trim();
        String email = req.adminEmail().toLowerCase().trim();

        if (reservedSlugs.contains(slug)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slug reservado: " + slug);
        }
        if (organizacaoRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ja existe organizacao com o slug: " + slug);
        }
        if (usuarioDiretorioRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email ja cadastrado no sistema: " + email);
        }

        String schema = schemaPrefix + slug;

        Organizacao org = new Organizacao();
        org.setNome(req.nome().trim());
        org.setSlug(slug);
        org.setSchemaName(schema);
        org.setPlano("BASICO");
        org.setAtivo(true);
        org = organizacaoRepository.save(org);

        try {
            migrationService.migrateTenant(schema);
            criarAdministradorInicial(schema, req.adminNome().trim(), email, req.adminSenha());
            usuarioDiretorioRepository.save(new UsuarioDiretorio(email, org.getId()));
        } catch (RuntimeException ex) {
            log.error("Falha no onboarding de '{}', desfazendo", slug, ex);
            safeRollback(schema, org.getId(), email);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Falha ao provisionar organizacao", ex);
        }

        log.info("Organizacao '{}' criada (schema {}), admin {}", slug, schema, email);
        return org;
    }

    private void criarAdministradorInicial(String schema, String nome, String email, String senha) {
        UUID adminId = UUID.randomUUID();
        String hash = passwordEncoder.encode(senha);
        jdbcTemplate.update(
                "INSERT INTO \"" + schema + "\".usuarios "
                        + "(id, email, senha_hash, nome, nivel, ativo, criado_em) "
                        + "VALUES (?, ?, ?, ?, ?, TRUE, now())",
                adminId, email, hash, nome, NivelHierarquico.ADMINISTRADOR.name());
        jdbcTemplate.update(
                "INSERT INTO \"" + schema + "\".preferencias_notificacao (usuario_id) VALUES (?)",
                adminId);
    }

    private void safeRollback(String schema, UUID orgId, String email) {
        try {
            migrationService.dropTenantSchema(schema);
        } catch (RuntimeException e) {
            log.error("Rollback: falha ao dropar schema {}", schema, e);
        }
        try {
            if (usuarioDiretorioRepository.existsByEmail(email)) {
                usuarioDiretorioRepository.deleteById(email);
            }
        } catch (RuntimeException e) {
            log.error("Rollback: falha ao remover diretorio {}", email, e);
        }
        try {
            organizacaoRepository.deleteById(orgId);
        } catch (RuntimeException e) {
            log.error("Rollback: falha ao remover organizacao {}", orgId, e);
        }
    }
}
