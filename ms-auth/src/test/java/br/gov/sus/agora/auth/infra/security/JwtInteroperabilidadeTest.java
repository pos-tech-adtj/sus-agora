package br.gov.sus.agora.auth.infra.security;

import br.gov.sus.agora.auth.domain.Perfil;
import br.gov.sus.agora.auth.domain.Usuario;
import br.gov.sus.agora.commons.seguranca.SegurancaAutoConfiguration;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtInteroperabilidadeTest {

    @Test
    void tokenEmitidoPeloAuthEhValidadoLocalmentePeloCommons() {
        byte[] chave = new byte[32];
        new SecureRandom().nextBytes(chave);
        String segredo = Base64.getEncoder().encodeToString(chave);
        UUID unidade = UUID.randomUUID();
        JwtService emissor = new JwtService(Clock.systemUTC(), segredo);
        var decoder = new SegurancaAutoConfiguration().jwtDecoder(segredo);

        Jwt operador = decoder.decode(emissor.emitirToken(new Usuario("operador", "hash", Perfil.OPERADOR, unidade, true)));
        assertThat(operador.getClaimAsString("perfil")).isEqualTo("OPERADOR");
        assertThat(operador.getClaimAsString("unidadeId")).isEqualTo(unidade.toString());

        Jwt gestor = decoder.decode(emissor.emitirToken(new Usuario("gestor", "hash", Perfil.GESTOR, null, true)));
        assertThat(gestor.getClaimAsString("perfil")).isEqualTo("GESTOR");
        assertThat(gestor.getClaimAsString("unidadeId")).isNull();

        JwtService emissorAntigo = new JwtService(
                Clock.fixed(Instant.now().minusSeconds(3600), ZoneOffset.UTC), segredo);
        String expirado = emissorAntigo.emitirToken(new Usuario("gestor", "hash", Perfil.GESTOR, null, true));
        assertThatThrownBy(() -> decoder.decode(expirado)).isInstanceOf(JwtException.class);
    }
}
