package com.gestao.equipe.service;

import com.gestao.equipe.dto.LoginRequest;
import com.gestao.equipe.dto.UsuarioResponse;
import com.gestao.equipe.entity.Organizacao;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.repository.OrganizacaoRepository;
import com.gestao.equipe.repository.UsuarioRepository;
import com.gestao.equipe.security.JwtService;
import com.gestao.equipe.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final OrganizacaoRepository organizacaoRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String baseDomain;

    public AuthService(AuthenticationManager authenticationManager,
                       UsuarioRepository usuarioRepository,
                       OrganizacaoRepository organizacaoRepository,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService,
                       @Value("${app.tenant.base-domain:localhost}") String baseDomain) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.organizacaoRepository = organizacaoRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.baseDomain = baseDomain;
    }

    /** Resultado do login: token (vai pro cookie) + dados do usuario + slug. */
    public record LoginResult(String token, UsuarioResponse usuario, String slug) {
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        Organizacao org = organizacaoAtual();
        String email = request.email().toLowerCase().trim();

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.senha()));
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou senha invalidos");
        }

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Usuario nao encontrado"));

        String token = jwtService.gerarToken(usuario, org.getId(), org.getSchemaName(), org.getSlug());
        log.info("Login: {} (org {})", usuario.getEmail(), org.getSlug());
        return new LoginResult(token, UsuarioResponse.from(usuario), org.getSlug());
    }

    @Transactional
    public void esqueciSenha(String email) {
        Organizacao org = organizacaoAtual();
        String normalizado = email.toLowerCase().trim();
        // Resposta silenciosa mesmo se o email nao existir (evita enumeracao de usuarios).
        usuarioRepository.findByEmailAndAtivoTrue(normalizado).ifPresent(usuario -> {
            String token = UUID.randomUUID().toString();
            usuario.setResetToken(token);
            usuario.setResetTokenExpiry(Instant.now().plus(1, ChronoUnit.HOURS));
            usuarioRepository.save(usuario);

            String link = "http://" + org.getSlug() + "." + baseDomain + ":5173/redefinir-senha?token=" + token;
            emailService.enviarRedefinicaoSenha(usuario.getEmail(), usuario.getNome(), link);
            log.info("Reset de senha solicitado para {} (org {})", usuario.getEmail(), org.getSlug());
        });
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        Usuario usuario = usuarioRepository.findByResetToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token invalido ou expirado"));

        if (usuario.getResetTokenExpiry() == null || usuario.getResetTokenExpiry().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token expirado. Solicite uma nova redefinicao");
        }

        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.setResetToken(null);
        usuario.setResetTokenExpiry(null);
        usuario.setAtivo(true);
        usuarioRepository.save(usuario);
        log.info("Senha redefinida para {}", usuario.getEmail());
    }

    /** A organizacao do subdominio atual (resolvida pelo TenantFilter). */
    private Organizacao organizacaoAtual() {
        String schema = TenantContext.get();
        if (schema == null || TenantContext.DEFAULT_TENANT.equals(schema)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Acesse pelo subdominio da sua organizacao (ex: suaorg.localhost)");
        }
        return organizacaoRepository.findBySchemaName(schema)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organizacao nao encontrada"));
    }
}
