package br.gov.sus.agora.unidades;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class MsUnidadesApplicationTests {
    private static final String EVENT_QUEUE_TEST = br.gov.sus.agora.commons.eventos.UnidadeEventos.QUEUE_UNIDADES;
    private static final String SECRET = Base64.getEncoder().encodeToString(
            (UUID.randomUUID().toString() + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8));

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("AUTH_JWT_SECRET", () -> SECRET);
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void healthRespondeUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void publicaCriacaoEAtualizacaoSomenteAposCommit() throws Exception {
        while (rabbitTemplate.receive(EVENT_QUEUE_TEST) != null) { }
        String corpo = """
                {"codigoCnes":"9912345","nome":"UBS Evento","tipo":"UBS","porte":"II",
                 "endereco":{"logradouro":"Rua C","numero":"30","bairro":"Centro","municipio":"São Paulo",
                 "codigoIbge":"3550308","uf":"SP","cep":"01001000"},
                 "latitude":-23.5,"longitude":-46.6,"statusOperacao":"ABERTA",
                 "funciona24h":false,"origemDado":"MANUAL","horarios":[],"especialidades":["PEDIATRIA"]}
                """;
        String gestor = bearer("GESTOR");
        String location = mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        org.springframework.amqp.core.Message criada = rabbitTemplate.receive(
                EVENT_QUEUE_TEST, 5000);
        org.assertj.core.api.Assertions.assertThat(criada).isNotNull();
        org.assertj.core.api.Assertions.assertThat(criada.getMessageProperties().getReceivedRoutingKey())
                .isEqualTo("unidade.criada");

        mvc.perform(put(location).header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo.replace("ABERTA", "FECHADA")))
                .andExpect(status().isOk());
        org.springframework.amqp.core.Message atualizada = rabbitTemplate.receive(
                EVENT_QUEUE_TEST, 5000);
        org.assertj.core.api.Assertions.assertThat(atualizada).isNotNull();
        org.assertj.core.api.Assertions.assertThat(atualizada.getMessageProperties().getReceivedRoutingKey())
                .isEqualTo("unidade.atualizada");
        org.assertj.core.api.Assertions.assertThat(new String(atualizada.getBody(), StandardCharsets.UTF_8))
                .contains("\"eventId\"", "\"payload\"", "\"statusOperacao\":\"FECHADA\"")
                .doesNotContain("telefone", "cpf", "diagnostico");
    }

    @Test
    void swaggerEOpenApiEstaoDisponiveis() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/unidades'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/unidades'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/unidades/{id}'].put").exists());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().isFound());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void fluxoCompletoDeUnidadeComSegurancaEPersistencia() throws Exception {
        String corpo = """
                {"codigoCnes":"7654321","nome":"UPA Centro","tipo":"UPA","porte":"II",
                 "endereco":{"logradouro":"Rua A","numero":"10","bairro":"Centro","municipio":"São Paulo",
                 "codigoIbge":"3550308","uf":"SP","cep":"01001000"},
                 "latitude":-23.5,"longitude":-46.6,"statusOperacao":"ABERTA",
                 "funciona24h":true,"origemDado":"MANUAL","horarios":[],"especialidades":["PEDIATRIA"]}
                """;
        String gestor = bearer("GESTOR");
        String location = mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.especialidades[0]").value("PEDIATRIA"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.endereco.uf").value("SP"));
        mvc.perform(get("/api/v1/unidades").param("tipo", "UPA").param("especialidade", "PEDIATRIA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
        mvc.perform(put(location).header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo.replace("ABERTA", "FECHADA")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statusOperacao").value("FECHADA"));
        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.statusOperacao").value("FECHADA"));
        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo.replace("-23.5", "91")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(put(location).header(HttpHeaders.AUTHORIZATION, bearer("OPERADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
    }

    @Test
    void especialidadesDaUnidadeVinculoTrocaViaPutEFiltro() throws Exception {
        String corpo = """
                {"codigoCnes":"8800001","nome":"UBS Jardim","tipo":"UBS","porte":"I",
                 "endereco":{"logradouro":"Rua B","numero":"20","bairro":"Jardim","municipio":"São Paulo",
                 "codigoIbge":"3550308","uf":"SP","cep":"01001000"},
                 "latitude":-23.6,"longitude":-46.7,"statusOperacao":"ABERTA",
                 "funciona24h":false,"origemDado":"MANUAL",
                 "horarios":[{"diaSemana":"MONDAY","abre":"07:00","fecha":"19:00"}],
                 "especialidades":ESPECIALIDADES}
                """;
        String gestor = bearer("GESTOR");

        String location = mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.replace("ESPECIALIDADES", "[\"PEDIATRIA\",\"CLINICA_GERAL\"]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.especialidades.length()").value(2))
                .andExpect(jsonPath("$.especialidades[0]").value("CLINICA_GERAL"))
                .andExpect(jsonPath("$.especialidades[1]").value("PEDIATRIA"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        mvc.perform(get("/api/v1/unidades").param("codigoIbge", "3550308").param("especialidade", "PEDIATRIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.codigoCnes == '8800001')]").exists());
        mvc.perform(get("/api/v1/unidades").param("especialidade", "ORTOPEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.codigoCnes == '8800001')]").doesNotExist());

        mvc.perform(put(location).header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.replace("ESPECIALIDADES", "[\"ORTOPEDIA\"]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.especialidades.length()").value(1))
                .andExpect(jsonPath("$.especialidades[0]").value("ORTOPEDIA"));
        mvc.perform(get(location)).andExpect(jsonPath("$.especialidades.length()").value(1))
                .andExpect(jsonPath("$.especialidades[0]").value("ORTOPEDIA"));
        mvc.perform(get("/api/v1/unidades").param("especialidade", "PEDIATRIA"))
                .andExpect(jsonPath("$.content[?(@.codigoCnes == '8800001')]").doesNotExist());
        mvc.perform(get("/api/v1/unidades").param("especialidade", "ORTOPEDIA"))
                .andExpect(jsonPath("$.content[?(@.codigoCnes == '8800001')]").exists());

        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.replace("8800001", "8800002").replace("ESPECIALIDADES", "[\"CARDIOLOGIA\"]")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(put(location).header(HttpHeaders.AUTHORIZATION, gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo.replace("ESPECIALIDADES", "[\"PEDIATRIA\",\"INEXISTENTE\"]")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get(location)).andExpect(jsonPath("$.especialidades[0]").value("ORTOPEDIA"));
    }

    private String bearer(String perfil) {
        var claims = JwtClaimsSet.builder().subject("teste").issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(120)).claim("perfil", perfil);
        if ("OPERADOR".equals(perfil)) {
            claims.claim("unidadeId", UUID.randomUUID().toString());
        }
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(Base64.getDecoder().decode(SECRET)))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }

}
