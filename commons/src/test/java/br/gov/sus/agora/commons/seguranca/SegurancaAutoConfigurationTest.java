package br.gov.sus.agora.commons.seguranca;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = SegurancaAutoConfigurationTest.AplicacaoTeste.class)
@AutoConfigureMockMvc
class SegurancaAutoConfigurationTest {

    private static final byte[] CHAVE = new byte[32];
    private static final String UNIDADE = UUID.randomUUID().toString();

    static {
        new SecureRandom().nextBytes(CHAVE);
    }

    @DynamicPropertySource
    static void configuracao(DynamicPropertyRegistry registry) {
        registry.add("AUTH_JWT_SECRET", () -> Base64.getEncoder().encodeToString(CHAVE));
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class AplicacaoTeste {
        @Bean
        ServicoProtegido servicoProtegido() {
            return new ServicoProtegido();
        }
    }

    static class ServicoProtegido {
        @PreAuthorize("hasRole('GESTOR')")
        public String somenteGestor() {
            return "permitido";
        }
    }

    @Autowired MockMvc mvc;
    @Autowired FilterChainProxy filtros;
    @Autowired ServicoProtegido servico;
    @Autowired org.springframework.security.oauth2.jwt.JwtDecoder decoder;

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rotasPublicasAceitamRequisicoesSemToken() throws Exception {
        for (String caminho : new String[]{"/api/v1/unidades", "/api/v1/unidades/123",
                "/api/v1/lotacao", "/api/v1/lotacao/123", "/api/v1/auth/login"}) {
            var requisicao = caminho.endsWith("/login") ? post(caminho) : get(caminho);
            mvc.perform(requisicao).andExpect(status().isNotFound());
        }
    }

    @Test
    void rotasProtegidasEEscritasExigemToken() throws Exception {
        mvc.perform(get("/api/v1/fichas"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("https://sus-agora/erros/nao-autenticado"));
        mvc.perform(post("/api/v1/unidades")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/lotacao")).andExpect(status().isUnauthorized());
    }

    @Test
    void validaAssinaturaExpiracaoEClaims() throws Exception {
        String valido = token(CHAVE, "OPERADOR", UNIDADE, Instant.now().plusSeconds(120));
        Jwt jwt = decoder.decode(valido);
        assertThat(jwt.getClaimAsString("unidadeId")).isEqualTo(UNIDADE);
        mvc.perform(get("/api/v1/fichas").header(HttpHeaders.AUTHORIZATION, "Bearer " + valido))
                .andExpect(status().isNotFound());

        byte[] outraChave = new byte[32];
        new SecureRandom().nextBytes(outraChave);
        for (String invalido : new String[]{
                token(outraChave, "OPERADOR", UNIDADE, Instant.now().plusSeconds(120)),
                token(CHAVE, "OPERADOR", UNIDADE, Instant.now().minusSeconds(1)),
                token(CHAVE, "DESCONHECIDO", UNIDADE, Instant.now().plusSeconds(120)),
                token(CHAVE, null, UNIDADE, Instant.now().plusSeconds(120)),
                token(CHAVE, "OPERADOR", null, Instant.now().plusSeconds(120)),
                token(CHAVE, "GESTOR", null, null),
                token(CHAVE, "OPERADOR", "invalido", Instant.now().plusSeconds(120))}) {
            mvc.perform(get("/api/v1/fichas").header(HttpHeaders.AUTHORIZATION, "Bearer " + invalido))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    void perfisSaoConvertidosEPermissaoNegadaEhProblemDetail() throws Exception {
        MockHttpServletResponse negado = executarMetodo(token(CHAVE, "OPERADOR", UNIDADE, Instant.now().plusSeconds(120)));
        assertThat(negado.getStatus()).isEqualTo(403);
        assertThat(negado.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(negado.getContentAsString()).contains("\"status\":403", "acesso-negado");

        MockHttpServletResponse permitido = executarMetodo(token(CHAVE, "GESTOR", null, Instant.now().plusSeconds(120)));
        assertThat(permitido.getStatus()).isEqualTo(200);
        assertThat(permitido.getContentAsString()).isEqualTo("permitido");
    }

    @Test
    void segredoInvalidoImpedeConfiguracao() {
        SegurancaAutoConfiguration configuracao = new SegurancaAutoConfiguration();
        assertThatThrownBy(() -> configuracao.jwtDecoder("inválido")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> configuracao.jwtDecoder(Base64.getEncoder().encodeToString(new byte[8])))
                .isInstanceOf(IllegalStateException.class);
    }

    private MockHttpServletResponse executarMetodo(String token) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/fichas");
        request.setServletPath("/api/v1/fichas");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtros.doFilter(request, response, (req, res) -> {
            String resultado = servico.somenteGestor();
            res.getWriter().write(resultado);
        });
        return response;
    }

    private static String token(byte[] chave, String perfil, String unidade, Instant expiracao) {
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder().subject("teste")
                .issuedAt(expiracao == null ? Instant.now() : expiracao.minusSeconds(120));
        if (expiracao != null) {
            claims.expiresAt(expiracao);
        }
        if (perfil != null) {
            claims.claim("perfil", perfil);
        }
        if (unidade != null) {
            claims.claim("unidadeId", unidade);
        }
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave)).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }
}
