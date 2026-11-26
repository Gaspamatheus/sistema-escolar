package br.com.sistemaescolar.security;

import br.com.sistemaescolar.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/** Emissão e validação dos tokens JWT (HMAC-SHA256). */
@Service
public class JwtService {

    private static final String EMISSOR = "sistema-escolar";

    private final SecretKey chave;
    private final long expiracaoMinutos;

    public JwtService(AppProperties props) {
        byte[] bytes = Decoders.BASE64.decode(props.getJwt().getSecret());
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret deve ter pelo menos 256 bits (32 bytes) em Base64.");
        }
        this.chave = Keys.hmacShaKeyFor(bytes);
        this.expiracaoMinutos = props.getJwt().getExpiracaoMinutos();
    }

    public String gerarToken(UsuarioAutenticado usuario) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .issuer(EMISSOR)
                .subject(usuario.getUsername())
                .claim("uid", usuario.getId())
                .claim("perfil", usuario.getPerfil().name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(expiracaoMinutos, ChronoUnit.MINUTES)))
                .signWith(chave)
                .compact();
    }

    /** Retorna o login (subject) se o token for válido e não estiver expirado. */
    public Optional<String> validarEExtrairLogin(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(chave)
                    .requireIssuer(EMISSOR)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long getExpiracaoMinutos() {
        return expiracaoMinutos;
    }
}
