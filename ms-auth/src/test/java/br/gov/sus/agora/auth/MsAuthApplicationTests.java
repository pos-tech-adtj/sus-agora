package br.gov.sus.agora.auth;

import br.gov.sus.agora.auth.domain.Perfil;
import br.gov.sus.agora.auth.domain.Usuario;
import br.gov.sus.agora.auth.infra.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "AUTH_DB_PASSWORD=test")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class MsAuthApplicationTests {

    private static final String SENHA_CORRETA = "Senha@123";
    private static final String SEGREDO_TESTE = Base64.getEncoder().encodeToString(
            (UUID.randomUUID().toString() + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8));
    private static final UUID UNIDADE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("AUTH_JWT_SECRET", () -> SEGREDO_TESTE);
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparUsuarios() {
        usuarioRepository.deleteAll();
    }

    @Test
    void contextLoads() {
        // Garante que Spring, Flyway e JPA iniciam corretamente.
    }

    @Test
    void loginValidoDeOperadorEmiteTokenComPerfilEUnidade() throws Exception {
        salvarUsuario("operador.teste", Perfil.OPERADOR, UNIDADE_ID, true);

        String resposta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"operador.teste","senha":"Senha@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.perfil").value("OPERADOR"))
                .andExpect(jsonPath("$.unidadeId").value(UNIDADE_ID.toString()))
                .andReturn().getResponse().getContentAsString();

        Claims claims = decodificarClaims(extrairToken(resposta));
        assertThat(claims.getSubject()).isEqualTo("operador.teste");
        assertThat(claims.get("perfil", String.class)).isEqualTo("OPERADOR");
        assertThat(claims.get("unidadeId", String.class)).isEqualTo(UNIDADE_ID.toString());
        assertThat(claims.getExpiration()).isNotNull();
        mvc.perform(get("/api/v1/recurso-inexistente")
                        .header(AUTHORIZATION, "Bearer " + extrairToken(resposta)))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginValidoDeGestorEmiteTokenSemUnidade() throws Exception {
        salvarUsuario("gestor.teste", Perfil.GESTOR, null, true);

        String resposta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"gestor.teste","senha":"Senha@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.perfil").value("GESTOR"))
                .andExpect(jsonPath("$.unidadeId").value(nullValue()))
                .andReturn().getResponse().getContentAsString();

        Claims claims = decodificarClaims(extrairToken(resposta));
        assertThat(claims.getSubject()).isEqualTo("gestor.teste");
        assertThat(claims.get("perfil", String.class)).isEqualTo("GESTOR");
        assertThat(claims.get("unidadeId")).isNull();
        assertThat(claims.getExpiration()).isNotNull();
    }

    @Test
    void senhaIncorretaRetorna401ProblemDetail() throws Exception {
        salvarUsuario("operador.teste", Perfil.OPERADOR, UNIDADE_ID, true);

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"operador.teste","senha":"senha-errada"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    void usuarioInativoRetorna401ProblemDetail() throws Exception {
        salvarUsuario("operador.inativo", Perfil.OPERADOR, UNIDADE_ID, false);

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"operador.inativo","senha":"Senha@123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void healthRespondeUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void swaggerEOpenApiEstaoDisponiveis() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().isFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private void salvarUsuario(String username, Perfil perfil, UUID unidadeId, boolean ativo) {
        usuarioRepository.save(new Usuario(
                username,
                passwordEncoder.encode(SENHA_CORRETA),
                perfil,
                unidadeId,
                ativo
        ));
    }

    private String extrairToken(String resposta) {
        String marcador = "\"accessToken\":\"";
        int inicio = resposta.indexOf(marcador);
        assertThat(inicio).isGreaterThanOrEqualTo(0);
        inicio += marcador.length();
        int fim = resposta.indexOf('\"', inicio);
        assertThat(fim).isGreaterThan(inicio);
        return resposta.substring(inicio, fim);
    }

    private Claims decodificarClaims(String token) {
        SecretKey chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SEGREDO_TESTE));
        return Jwts.parser()
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
