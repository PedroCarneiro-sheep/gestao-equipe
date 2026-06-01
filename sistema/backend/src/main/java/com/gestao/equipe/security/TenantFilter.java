package com.gestao.equipe.security;

import com.gestao.equipe.entity.Organizacao;
import com.gestao.equipe.repository.OrganizacaoRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Resolve o tenant a partir do subdominio do header Host e popula o
 * {@link TenantContext} pela duracao da request.
 *
 *  - {@code acme.localhost:8080}  -> slug "acme" -> schema "tenant_acme"
 *  - {@code localhost:8080}       -> sem tenant (rota global/onboarding -> schema public)
 *  - slug reservado (api, www...) -> tratado como sem tenant
 *
 * Se o subdominio aponta para uma org inexistente ou inativa, responde 404.
 */
@Component
@Order(Integer.MIN_VALUE + 10)
public class TenantFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TenantFilter.class);

    private final OrganizacaoRepository organizacaoRepository;
    private final String baseDomain;
    private final Set<String> reservedSlugs;

    public TenantFilter(OrganizacaoRepository organizacaoRepository,
                        @Value("${app.tenant.base-domain:localhost}") String baseDomain,
                        @Value("${app.tenant.reserved-slugs:}") String reservedSlugsCsv) {
        this.organizacaoRepository = organizacaoRepository;
        this.baseDomain = baseDomain.toLowerCase();
        this.reservedSlugs = Arrays.stream(reservedSlugsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String slug = extractSlug(request.getServerName());

            if (slug == null) {
                // Sem subdominio de tenant: rota global (onboarding, swagger, health).
                TenantContext.set(TenantContext.DEFAULT_TENANT);
                chain.doFilter(request, response);
                return;
            }

            Optional<Organizacao> org = organizacaoRepository.findBySlugAndAtivoTrue(slug);
            if (org.isEmpty()) {
                log.debug("Subdominio '{}' nao corresponde a organizacao ativa", slug);
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"erro\":\"Organizacao nao encontrada\"}");
                return;
            }

            TenantContext.set(org.get().getSchemaName());
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * Extrai o slug do hostname. Retorna null quando nao ha subdominio de tenant
     * (host == base-domain, IP, ou slug reservado).
     */
    private String extractSlug(String host) {
        if (host == null) {
            return null;
        }
        host = host.toLowerCase();

        if (host.equals(baseDomain) || isIpAddress(host)) {
            return null;
        }
        if (!host.endsWith("." + baseDomain)) {
            return null;
        }

        String prefix = host.substring(0, host.length() - baseDomain.length() - 1);
        // Pega so o primeiro rotulo (acme.foo.localhost -> "acme").
        int dot = prefix.indexOf('.');
        String slug = (dot >= 0) ? prefix.substring(0, dot) : prefix;

        if (slug.isBlank() || reservedSlugs.contains(slug)) {
            return null;
        }
        return slug;
    }

    private boolean isIpAddress(String host) {
        return host.matches("^\\d{1,3}(\\.\\d{1,3}){3}$");
    }
}
