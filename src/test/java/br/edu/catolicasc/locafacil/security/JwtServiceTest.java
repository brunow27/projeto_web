package br.edu.catolicasc.locafacil.security;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.catolicasc.locafacil.entity.Perfil;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    @Test
    void tokenGeradoContemEmailPerfilEExpiracao() {
        JwtService service = new JwtService("locafacil-test-secret-with-at-least-32-bytes", 3600);

        String token = service.gerarToken("teste@locafacil.local", Perfil.ADMIN);
        var claims = service.validarEObterClaims(token);

        assertThat(claims.getSubject()).isEqualTo("teste@locafacil.local");
        assertThat(claims.get("perfil", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getExpiration()).isAfter(new java.util.Date());
    }
}
