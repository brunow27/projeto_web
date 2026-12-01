package br.edu.catolicasc.locafacil.security;

import br.edu.catolicasc.locafacil.entity.Perfil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey chave;
    private final long expiracaoSegundos;

    public JwtService(@Value("\${locafacil.jwt.secret}") String segredo,
                      @Value("\${locafacil.jwt.expiration-seconds:28800}") long expiracaoSegundos) {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT secret precisa ter pelo menos 32 bytes");
        }
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.expiracaoSegundos = expiracaoSegundos;
    }

    public String gerarToken(String email, Perfil perfil) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("perfil", perfil.name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plusSeconds(expiracaoSegundos)))
                .signWith(chave)
                .compact();
    }

    public Claims validarEObterClaims(String token) {
        return Jwts.parser().verifyWith(chave).build()
                .parseSignedClaims(token).getPayload();
    }

    public long getExpiracaoSegundos() {
        return expiracaoSegundos;
    }
}
