package br.gov.sus.agora.unidades.infra;

import br.gov.sus.agora.unidades.domain.Especialidade;
import br.gov.sus.agora.unidades.domain.PorteUnidade;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import br.gov.sus.agora.unidades.domain.Unidade;
import br.gov.sus.agora.unidades.domain.OrigemDado;
import br.gov.sus.agora.unidades.domain.StatusOperacao;
import br.gov.sus.agora.unidades.api.dto.UnidadeRequest;
import br.gov.sus.agora.unidades.application.UnidadeMapper;
import br.gov.sus.agora.unidades.application.UnidadeService;
import br.gov.sus.agora.unidades.mensageria.UnidadeEventoMapper;
import br.gov.sus.agora.commons.erro.ConflitoException;
import br.gov.sus.agora.commons.erro.RegraNegocioException;
import br.gov.sus.agora.commons.erro.RecursoNaoEncontradoException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Roda as migrations do zero num PostgreSQL real e confere o mapeamento JPA e as constraints. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@Import({UnidadeService.class, UnidadeMapper.class, UnidadeEventoMapper.class, ValidationAutoConfiguration.class})
class UnidadeRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    private UnidadeRepository unidades;

    @Autowired
    private EspecialidadeRepository especialidades;

    @Autowired
    private EntityManager em;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UnidadeService service;

    @Test
    void salvaUnidadeComHorariosEEspecialidades() {
        var pediatria = especialidades.findByCodigo("PEDIATRIA").orElseThrow();
        var clinica = especialidades.findByCodigo("CLINICA_GERAL").orElseThrow();

        var unidade = upaCentro("1234567");
        unidade.adicionarHorario(DayOfWeek.MONDAY, LocalTime.of(7, 0), LocalTime.of(19, 0));
        unidade.adicionarHorario(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        unidade.substituirEspecialidades(List.of(pediatria, clinica));
        unidades.saveAndFlush(unidade);
        em.clear();

        var salva = unidades.findByCodigoCnes("1234567").orElseThrow();
        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getPorte()).isEqualTo(PorteUnidade.II);
        assertThat(salva.getLatitude()).isEqualByComparingTo("-23.550520");
        assertThat(salva.getCreatedAt()).isNotNull();
        assertThat(salva.getHorarios()).extracting(h -> h.getDiaSemana())
                .containsExactly(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
        assertThat(salva.getEspecialidades()).extracting(Especialidade::getCodigo)
                .containsExactlyInAnyOrder("PEDIATRIA", "CLINICA_GERAL");

        Short diaGravado = jdbc.queryForObject(
                "select dia_semana from unidade_horario where abre = '08:00'", Short.class);
        assertThat(diaGravado).isEqualTo((short) 6);
    }

    @Test
    void removerUnidadeApagaHorariosEVinculos() {
        var pediatria = especialidades.findByCodigo("PEDIATRIA").orElseThrow();
        var unidade = upaCentro("7654321");
        unidade.adicionarHorario(DayOfWeek.MONDAY, LocalTime.of(7, 0), LocalTime.of(19, 0));
        unidade.substituirEspecialidades(List.of(pediatria));
        unidades.saveAndFlush(unidade);

        unidades.delete(unidade);
        unidades.flush();

        assertThat(contar("unidade_horario")).isZero();
        assertThat(contar("unidade_especialidade")).isZero();
        assertThat(especialidades.findByCodigo("PEDIATRIA")).isPresent();
    }

    @Test
    void seedCarregaEspecialidadesAtivas() {
        assertThat(especialidades.findAll()).extracting(Especialidade::getCodigo).contains(
                "CLINICA_GERAL", "PEDIATRIA", "ORTOPEDIA", "GINECOLOGIA_OBSTETRICIA",
                "MEDICINA_FAMILIA", "ODONTOLOGIA", "SAUDE_MENTAL", "CIRURGIA_GERAL");
        assertThat(especialidades.findAll()).allMatch(Especialidade::isAtiva);
    }

    @Test
    void codigoCnesEhUnico() {
        unidades.saveAndFlush(upaCentro("1111111"));

        assertThatThrownBy(() -> unidades.saveAndFlush(upaCentro("1111111")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoRecusaPorteIncompativelComOTipo() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into unidade (codigo_cnes, nome, tipo, porte, logradouro, municipio, codigo_ibge, uf, latitude, longitude)
                values ('2222222', 'UPA Teste', 'UPA', 'IV', 'Rua A', 'São Paulo', '3550308', 'SP', -23.5, -46.6)
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoRecusaCodigoCnesForaDoFormato() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into unidade (codigo_cnes, nome, tipo, porte, logradouro, municipio, codigo_ibge, uf, latitude, longitude)
                values ('12AB', 'UPA Teste', 'UPA', 'I', 'Rua A', 'São Paulo', '3550308', 'SP', -23.5, -46.6)
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void indicesDoCardForamCriados() {
        List<String> indices = jdbc.queryForList(
                "select indexname from pg_indexes where schemaname = 'public'", String.class);

        assertThat(indices).contains(
                "ix_unidade_latitude_longitude",
                "ix_unidade_tipo_status_operacao",
                "ix_unidade_codigo_ibge",
                "ix_unidade_especialidade_especialidade");
    }

    @Test
    void filtrosCombinadosEPaginacaoContamSemDuplicar() {
        var pediatria = especialidades.findByCodigo("PEDIATRIA").orElseThrow();
        var clinica = especialidades.save(new Especialidade("CLINICA", "Clínica"));
        var primeira = upaCentro("3000001");
        primeira.substituirEspecialidades(List.of(pediatria, clinica));
        var segunda = upaCentro("3000002");
        segunda.substituirEspecialidades(List.of(pediatria));
        segunda.setStatusOperacao(StatusOperacao.FECHADA);
        var outra = new Unidade("3000003", "UBS Teste", TipoUnidade.UBS, PorteUnidade.IV);
        outra.definirEndereco("Rua B", null, null, "Curitiba", "4106902", "PR", null);
        outra.definirLocalizacao(BigDecimal.ZERO, BigDecimal.ZERO);
        outra.substituirEspecialidades(List.of(pediatria));
        unidades.saveAllAndFlush(List.of(primeira, segunda, outra));
        em.clear();

        var pagina = unidades.buscar(TipoUnidade.UPA, "SP", "3550308", "PEDIATRIA",
                PageRequest.of(0, 1, Sort.by("codigoCnes")));
        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getTotalPages()).isEqualTo(2);
        assertThat(pagina.getContent()).extracting(Unidade::getCodigoCnes).containsExactly("3000001");
        assertThat(unidades.buscar(TipoUnidade.UPA, "SP", null, "PEDIATRIA", PageRequest.of(1, 1, Sort.by("codigoCnes")))
                .getContent()).extracting(Unidade::getCodigoCnes).containsExactly("3000002");
        assertThat(unidades.buscar(null, null, null, "CLINICA", PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(unidades.buscar(null, "PR", null, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
        assertThat(unidades.buscar(null, null, "4106902", null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);
    }

    @Test
    void criaEAtualizaHorariosEspecialidadesEStatusSemExcluir() {
        especialidades.saveAndFlush(new Especialidade("CLINICA", "Clínica"));
        var criada = service.criar(request("4000001", TipoUnidade.UPA, PorteUnidade.II,
                BigDecimal.valueOf(90), List.of("PEDIATRIA"), StatusOperacao.ABERTA));
        assertThat(criada.especialidades()).containsExactly("PEDIATRIA");

        var atualizada = service.atualizar(criada.id(), request("4000001", TipoUnidade.UBS, PorteUnidade.IV,
                BigDecimal.valueOf(-90), List.of("CLINICA"), StatusOperacao.FECHADA));
        em.clear();
        var salva = service.consultar(criada.id());
        assertThat(salva.statusOperacao()).isEqualTo(StatusOperacao.FECHADA);
        assertThat(salva.especialidades()).containsExactly("CLINICA");
        assertThat(salva.horarios()).hasSize(1);
        assertThat(atualizada.tipo()).isEqualTo(TipoUnidade.UBS);
        assertThat(unidades.existsById(criada.id())).isTrue();
    }

    @Test
    void aplicaRegrasDeCnesPorteCoordenadasEEspecialidades() {
        var ativa = especialidades.findByCodigo("PEDIATRIA").orElseThrow();
        var inativa = new Especialidade("INATIVA", "Inativa");
        inativa.setAtiva(false);
        especialidades.saveAndFlush(inativa);
        var valida = request("5000001", TipoUnidade.UPA, PorteUnidade.I, BigDecimal.ZERO,
                List.of(ativa.getCodigo()), StatusOperacao.ABERTA);
        var criada = service.criar(valida);
        assertThatThrownBy(() -> service.criar(valida)).isInstanceOf(ConflitoException.class);
        assertThatThrownBy(() -> service.atualizar(criada.id(), request("5000002", TipoUnidade.UPA, PorteUnidade.I,
                BigDecimal.ZERO, List.of("PEDIATRIA"), StatusOperacao.ABERTA))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.criar(request("5000003", TipoUnidade.UPA, PorteUnidade.IV,
                BigDecimal.ZERO, List.of(), StatusOperacao.ABERTA))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.criar(request("5000004", TipoUnidade.UPA, PorteUnidade.I,
                new BigDecimal("90.000001"), List.of(), StatusOperacao.ABERTA))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.criar(request("5000005", TipoUnidade.UPA, PorteUnidade.I,
                BigDecimal.ZERO, List.of("INATIVA"), StatusOperacao.ABERTA))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.criar(request("5000006", TipoUnidade.UPA, PorteUnidade.I,
                BigDecimal.ZERO, List.of("AUSENTE"), StatusOperacao.ABERTA))).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.atualizar(criada.id(), request("5000001", TipoUnidade.UPA, PorteUnidade.IV,
                BigDecimal.ZERO, List.of(), StatusOperacao.FECHADA))).isInstanceOf(RegraNegocioException.class);
        assertThat(service.consultar(criada.id()).statusOperacao()).isEqualTo(StatusOperacao.ABERTA);
        assertThatThrownBy(() -> service.consultar(java.util.UUID.randomUUID())).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void cadastrosConcorrentesComMesmoCnesResultamEmUmConflito() throws Exception {
        var inicio = new CountDownLatch(1);
        var requisicao = request("9876543", TipoUnidade.UPA, PorteUnidade.I, BigDecimal.ZERO,
                List.of(), StatusOperacao.ABERTA);
        try (var executor = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<String> cadastrar = () -> {
                if (!inicio.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Tempo esgotado aguardando teste concorrente.");
                }
                try {
                    service.criar(requisicao);
                    return "criada";
                } catch (ConflitoException ex) {
                    return "conflito";
                }
            };
            var primeira = executor.submit(cadastrar);
            var segunda = executor.submit(cadastrar);
            inicio.countDown();
            assertThat(List.of(primeira.get(20, TimeUnit.SECONDS), segunda.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("criada", "conflito");
        } finally {
            jdbc.update("delete from unidade where codigo_cnes = ?", "9876543");
        }
    }

    private UnidadeRequest request(String cnes, TipoUnidade tipo, PorteUnidade porte, BigDecimal latitude,
                                   List<String> especialidades, StatusOperacao status) {
        return new UnidadeRequest(cnes, "Unidade", tipo, porte,
                new UnidadeRequest.Endereco("Rua A", "1", "Centro", "São Paulo", "3550308", "SP", "01001000"),
                latitude, BigDecimal.valueOf(180), null, status, false, OrigemDado.MANUAL,
                List.of(new UnidadeRequest.Horario(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(17, 0))),
                especialidades);
    }

    private Unidade upaCentro(String cnes) {
        var unidade = new Unidade(cnes, "UPA Centro", TipoUnidade.UPA, PorteUnidade.II);
        unidade.definirEndereco("Rua das Flores", "100", "Centro", "São Paulo", "3550308", "SP", "01001000");
        unidade.definirLocalizacao(new BigDecimal("-23.550520"), new BigDecimal("-46.633308"));
        unidade.setFunciona24h(true);
        return unidade;
    }

    private int contar(String tabela) {
        return jdbc.queryForObject("select count(*) from " + tabela, Integer.class);
    }
}
