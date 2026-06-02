package com.gestao.equipe.controller;

import com.gestao.equipe.dto.EsqueciSenhaRequest;
import com.gestao.equipe.dto.LoginRequest;
import com.gestao.equipe.dto.LoginResponse;
import com.gestao.equipe.dto.RedefinirSenhaRequest;
import com.gestao.equipe.dto.UsuarioResponse;
import com.gestao.equipe.entity.Usuario;
import com.gestao.equipe.repository.UsuarioRepository;
import com.gestao.equipe.security.AuthPrincipal;
import com.gestao.equipe.security.CurrentUser;
import com.gestao.equipe.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UsuarioRepository usuarioRepository;
    private final CurrentUser currentUser;
    private final String cookieName;
    private final boolean cookieSecure;
    private final String cookieDomain;
    private final long cookieMaxAgeSeconds;

    public AuthController(AuthService authService,
                          UsuarioRepository usuarioRepository,
                          CurrentUser currentUser,
                          com.gestao.equipe.security.JwtService jwtService,
                          @Value("${app.jwt.cookie-name:gestao_equipe_token}") String cookieName,
                          @Value("${app.jwt.cookie-secure:false}") boolean cookieSecure,
                          @Value("${app.jwt.cookie-domain:}") String cookieDomain) {
        this.authService = authService;
        this.usuarioRepository = usuarioRepository;
        this.currentUser = currentUser;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
        this.cookieDomain = cookieDomain;
        this.cookieMaxAgeSeconds = jwtService.getExpirationSeconds();
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request);
        ResponseCookie cookie = buildCookie(result.token(), cookieMaxAgeSeconds);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse(result.usuario(), result.slug()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        ResponseCookie cookie = buildCookie("", 0);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @GetMapping("/me")
    public LoginResponse me() {
        AuthPrincipal principal = currentUser.get();
        Usuario usuario = usuarioRepository.findById(principal.usuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessao invalida"));
        return new LoginResponse(UsuarioResponse.from(usuario), principal.slug());
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<Void> esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest request) {
        authService.esqueciSenha(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Void> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest request) {
        authService.redefinirSenha(request.token(), request.novaSenha());
        return ResponseEntity.noContent().build();
    }

    private ResponseCookie buildCookie(String value, long maxAgeSeconds) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds);
        if (cookieDomain != null && !cookieDomain.isBlank()) {
            builder.domain(cookieDomain);
        }
        return builder.build();
    }
}
