package br.gov.sus.agora.auth.infra.security;

import br.gov.sus.agora.auth.domain.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtService {

    public static final long EXPIRATION_SECONDS = 1_800L;

    private final Clock clock;
    private final SecretKey signingKey;

    public JwtService(
            Clock clock,
            @Value("${security.jwt.secret}") String secretBase64
    ) {
        this.clock = clock;
        this.signingKey = criarChave(secretBase64);
    }

    public String emitirToken(Usuario usuario) {
        Instant agora = clock.instant();
        Instant expiracao = agora.plusSeconds(EXPIRATION_SECONDS);

        Map<String, Object> claims = new HashMap<>();
        claims.put("perfil", usuario.getPerfil().name());
        // O claim existe também para GESTOR, cujo valor é JSON null.
        claims.put("unidadeId", usuario.getUnidadeId() == null ? null : usuario.getUnidadeId().toString());

        return Jwts.builder()
                .claims(claims)
                .subject(usuario.getUsername())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiracao))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    private static SecretKey criarChave(String secretBase64) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException("A variável AUTH_JWT_SECRET deve conter uma chave Base64.");
        }

        final byte[] chave;
        try {
            chave = Decoders.BASE64.decode(secretBase64);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("AUTH_JWT_SECRET não contém uma chave Base64 válida.", ex);
        }

        if (chave.length < 32) {
            throw new IllegalStateException("AUTH_JWT_SECRET deve decodificar para pelo menos 32 bytes (256 bits).");
        }

        return Keys.hmacShaKeyFor(chave);
    }
}
