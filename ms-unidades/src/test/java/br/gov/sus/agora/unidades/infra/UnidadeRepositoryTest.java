package br.gov.sus.agora.unidades.infra;

import br.gov.sus.agora.unidades.domain.Especialidade;
import br.gov.sus.agora.unidades.domain.PorteUnidade;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import br.gov.sus.agora.unidades.domain.Unidade;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Roda as migrations do zero num PostgreSQL real e confere o mapeamento JPA e as constraints. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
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

    @Test
    void salvaUnidadeComHorariosEEspecialidades() {
        var pediatria = especialidades.save(new Especialidade("PEDIATRIA", "Pediatria"));
        var clinica = especialidades.save(new Especialidade("CLINICA_GERAL", "Clínica geral"));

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
        var pediatria = especialidades.save(new Especialidade("PEDIATRIA", "Pediatria"));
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
