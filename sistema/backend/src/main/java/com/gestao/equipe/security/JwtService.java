package com.gestao.equipe.security;

import com.gestao.equipe.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Emite e valida o JWT da sessao. O token e auto-contido (carrega nivel, org e
 * schema do tenant), entao as requests autenticadas nao precisam bater no banco
 * — o {@link JwtCookieAuthFilter} monta o principal direto das claims.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-hours:8}") long expirationHours) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret precisa ter pelo menos 32 caracteres (HS256) — backend nao pode iniciar");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = Duration.ofHours(expirationHours).toMillis();
    }

    public String gerarToken(Usuario usuario, UUID organizacaoId, String schemaName, String slug) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("usuarioId", usuario.getId().toString())
                .claim("nivel", usuario.getNivel().name())
                .claim("organizacaoId", organizacaoId.toString())
                .claim("schemaName", schemaName)
                .claim("slug", slug)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(key)
                .compact();
    }

    /** Valida assinatura + expiracao e devolve as claims. Lanca JwtException se invalido. */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }
}
