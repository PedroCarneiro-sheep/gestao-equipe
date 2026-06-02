package com.gestao.equipe.security;

import com.gestao.equipe.enums.NivelHierarquico;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Autentica a request a partir do JWT (cookie HttpOnly ou header Bearer pro Swagger).
 * Monta o {@link AuthPrincipal} direto das claims (sem hit no banco) e, por seguranca,
 * exige que o schema do token bata com o tenant resolvido pelo subdominio — assim um
 * token de {@code tenant_acme} nao vale em {@code outra.localhost}.
 */
@Component
public class JwtCookieAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtCookieAuthFilter.class);

    private final JwtService jwtService;
    private final String cookieName;

    public JwtCookieAuthFilter(JwtService jwtService,
                               @Value("${app.jwt.cookie-name:gestao_equipe_token}") String cookieName) {
        this.jwtService = jwtService;
        this.cookieName = cookieName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String token = resolveToken(request);
        if (token == null || SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.parse(token);
            String tokenSchema = claims.get("schemaName", String.class);
            String currentTenant = TenantContext.get();

            // O token so vale dentro do tenant pra onde foi emitido.
            boolean tenantRequest = currentTenant != null && !TenantContext.DEFAULT_TENANT.equals(currentTenant);
            if (tenantRequest && !currentTenant.equals(tokenSchema)) {
                log.debug("Token do schema '{}' apresentado no tenant '{}' — ignorado", tokenSchema, currentTenant);
                chain.doFilter(request, response);
                return;
            }

            AuthPrincipal principal = new AuthPrincipal(
                    UUID.fromString(claims.get("usuarioId", String.class)),
                    claims.getSubject(),
                    NivelHierarquico.valueOf(claims.get("nivel", String.class)),
                    UUID.fromString(claims.get("organizacaoId", String.class)),
                    tokenSchema,
                    claims.get("slug", String.class));

            var authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority(principal.nivel().name())));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception e) {
            log.debug("JWT invalido: {}", e.getMessage());
        }

        chain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                    return cookie.getValue();
                }
            }
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
