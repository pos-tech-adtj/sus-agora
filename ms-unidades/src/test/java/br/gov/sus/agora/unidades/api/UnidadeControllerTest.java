package br.gov.sus.agora.unidades.api;

import br.gov.sus.agora.commons.configuracao.CommonsAutoConfiguration;
import br.gov.sus.agora.commons.erro.ConflitoException;
import br.gov.sus.agora.commons.erro.RecursoNaoEncontradoException;
import br.gov.sus.agora.commons.erro.RegraNegocioException;
import br.gov.sus.agora.commons.seguranca.SegurancaAutoConfiguration;
import br.gov.sus.agora.unidades.api.dto.UnidadeRequest;
import br.gov.sus.agora.unidades.api.dto.UnidadeResponse;
import br.gov.sus.agora.unidades.application.UnidadeService;
import br.gov.sus.agora.unidades.domain.OrigemDado;
import br.gov.sus.agora.unidades.domain.PorteUnidade;
import br.gov.sus.agora.unidades.domain.StatusOperacao;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UnidadeController.class)
@Import({SegurancaAutoConfiguration.class, CommonsAutoConfiguration.class})
class UnidadeControllerTest {
    private static final byte[] CHAVE = new byte[32];
    private static final UUID ID = UUID.randomUUID();
    private static final String REQUEST = """
            {"codigoCnes":"1234567","nome":"UPA Centro","tipo":"UPA","porte":"II",
             "endereco":{"logradouro":"Rua A","numero":"10","bairro":"Centro","municipio":"São Paulo",
             "codigoIbge":"3550308","uf":"SP","cep":"01001000"},
             "latitude":-23.5,"longitude":-46.6,"telefone":"123","statusOperacao":"ABERTA",
             "funciona24h":true,"origemDado":"MANUAL","horarios":[],"especialidades":["PEDIATRIA"]}
            """;

    static {
        new SecureRandom().nextBytes(CHAVE);
    }

    @DynamicPropertySource
    static void secret(DynamicPropertyRegistry registry) {
        registry.add("AUTH_JWT_SECRET", () -> Base64.getEncoder().encodeToString(CHAVE));
    }

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UnidadeService service;

    @Test
    void consultasPublicasPaginadasEDetalhe() throws Exception {
        when(service.listar(any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(resposta())));
        when(service.consultar(ID)).thenReturn(resposta());
        mvc.perform(get("/api/v1/unidades").param("tipo", "UPA").param("uf", "SP")
                        .param("codigoIbge", "3550308").param("especialidade", "PEDIATRIA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].codigoCnes").value("1234567"));
        verify(service).listar(eq(TipoUnidade.UPA), eq("SP"), eq("3550308"), eq("PEDIATRIA"), any(Pageable.class));
        mvc.perform(get("/api/v1/unidades/{id}", ID)).andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco.uf").value("SP"));
    }

    @Test
    void gestorPodeCriarEAtualizar() throws Exception {
        when(service.criar(any(UnidadeRequest.class))).thenReturn(resposta());
        when(service.atualizar(eq(ID), any(UnidadeRequest.class))).thenReturn(resposta());
        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, bearer("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated()).andExpect(header().string("Location",
                        "http://localhost/api/v1/unidades/" + ID));
        mvc.perform(put("/api/v1/unidades/{id}", ID).header(HttpHeaders.AUTHORIZATION, bearer("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk());
    }

    @Test
    void escritaExigeTokenEPerfilGestor() throws Exception {
        for (var requisicao : List.of(post("/api/v1/unidades"), put("/api/v1/unidades/{id}", ID))) {
            mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        for (var requisicao : List.of(post("/api/v1/unidades"), put("/api/v1/unidades/{id}", ID))) {
            mvc.perform(requisicao.header(HttpHeaders.AUTHORIZATION, bearer("GESTOR", Instant.now().minusSeconds(1)))
                            .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        for (var requisicao : List.of(post("/api/v1/unidades"), put("/api/v1/unidades/{id}", ID))) {
            mvc.perform(requisicao.header(HttpHeaders.AUTHORIZATION, bearer("OPERADOR"))
                            .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
    }

    @Test
    void errosDeValidacaoENegocioSaoProblemDetail() throws Exception {
        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, bearer("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST.replace("1234567", "12")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/unidades").param("size", "101"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        when(service.consultar(ID)).thenThrow(new RecursoNaoEncontradoException("Unidade não encontrada."));
        mvc.perform(get("/api/v1/unidades/{id}", ID)).andExpect(status().isNotFound());
        when(service.criar(any())).thenThrow(new ConflitoException("CNES já cadastrado."));
        mvc.perform(post("/api/v1/unidades").header(HttpHeaders.AUTHORIZATION, bearer("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        when(service.atualizar(eq(ID), any())).thenThrow(new RegraNegocioException("Porte inválido."));
        mvc.perform(put("/api/v1/unidades/{id}", ID).header(HttpHeaders.AUTHORIZATION, bearer("GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.status").value(422));
    }

    private static UnidadeResponse resposta() {
        return new UnidadeResponse(ID, "1234567", "UPA Centro", TipoUnidade.UPA, PorteUnidade.II,
                new UnidadeResponse.Endereco("Rua A", "10", "Centro", "São Paulo", "3550308", "SP", "01001000"),
                new BigDecimal("-23.5"), new BigDecimal("-46.6"), "123", StatusOperacao.ABERTA,
                true, OrigemDado.MANUAL, List.of(), List.of("PEDIATRIA"), Instant.now(), Instant.now());
    }

    private static String bearer(String perfil) {
        return bearer(perfil, Instant.now().plusSeconds(120));
    }

    private static String bearer(String perfil, Instant expiracao) {
        var claims = JwtClaimsSet.builder().subject("teste").issuedAt(expiracao.minusSeconds(120))
                .expiresAt(expiracao).claim("perfil", perfil);
        if ("OPERADOR".equals(perfil)) {
            claims.claim("unidadeId", UUID.randomUUID().toString());
        }
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(CHAVE)).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }
}
