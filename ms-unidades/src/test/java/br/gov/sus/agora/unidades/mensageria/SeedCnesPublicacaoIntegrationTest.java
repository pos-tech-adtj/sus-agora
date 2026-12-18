package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeCriadaEvent;
import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida as migrations dev e o CommandLineRunner que publica as unidades semeadas. */
@SpringBootTest
@ActiveProfiles("dev")
@Testcontainers
class SeedCnesPublicacaoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        String secret = Base64.getEncoder().encodeToString(
                (UUID.randomUUID().toString() + UUID.randomUUID().toString()).getBytes(StandardCharsets.UTF_8));
        registry.add("AUTH_JWT_SECRET", () -> secret);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired RabbitTemplate rabbitTemplate;

    @Test
    void importaUnidadesReaisComEspecialidadesEPublicaEventoParaCadaUma() {
        List<String> cnes = jdbc.queryForList("""
                SELECT codigo_cnes FROM unidade
                WHERE codigo_ibge = '3550308' AND origem_dado = 'CNES'
                ORDER BY codigo_cnes
                """, String.class);
        assertThat(cnes).containsExactly("2029189", "2789183", "4050215", "6148344");
        Map<String, UUID> ids = jdbc.query("SELECT codigo_cnes, id FROM unidade WHERE codigo_ibge = '3550308'",
                rs -> {
                    Map<String, UUID> resultado = new java.util.HashMap<>();
                    while (rs.next()) {
                        resultado.put(rs.getString("codigo_cnes"), rs.getObject("id", UUID.class));
                    }
                    return resultado;
                });
        assertThat(ids).containsEntry("2029189", UUID.fromString("10000000-0000-0000-0000-000000000001"))
                .containsEntry("6148344", UUID.fromString("10000000-0000-0000-0000-000000000002"))
                .containsEntry("4050215", UUID.fromString("10000000-0000-0000-0000-000000000003"))
                .containsEntry("2789183", UUID.fromString("10000000-0000-0000-0000-000000000004"));

        Integer totalEspecialidades = jdbc.queryForObject("SELECT count(*) FROM especialidade", Integer.class);
        Integer totalVinculos = jdbc.queryForObject("SELECT count(*) FROM unidade_especialidade", Integer.class);
        Integer totalHorariosPirituba = jdbc.queryForObject("""
                SELECT count(*) FROM unidade_horario h
                JOIN unidade u ON u.id = h.unidade_id
                WHERE u.codigo_cnes = '2789183'
                """, Integer.class);
        Integer totalHorariosSantana = jdbc.queryForObject("""
                SELECT count(*) FROM unidade_horario h
                JOIN unidade u ON u.id = h.unidade_id
                WHERE u.codigo_cnes = '4050215'
                """, Integer.class);
        assertThat(totalEspecialidades).isEqualTo(9);
        assertThat(totalVinculos).isEqualTo(19);
        assertThat(totalHorariosPirituba).isEqualTo(5);
        assertThat(totalHorariosSantana).isEqualTo(5);

        List<UnidadeCriadaEvent> eventos = java.util.stream.IntStream.range(0, 4)
                .mapToObj(i -> rabbitTemplate.receiveAndConvert(UnidadeEventos.QUEUE_UNIDADE_CRIADA))
                .map(mensagem -> {
                    assertThat(mensagem).isInstanceOf(UnidadeCriadaEvent.class);
                    return (UnidadeCriadaEvent) mensagem;
                })
                .toList();
        assertThat(eventos).hasSize(4)
                .allSatisfy(evento -> assertThat(evento.origemDado()).isEqualTo("CNES"));
        assertThat(eventos).extracting(UnidadeCriadaEvent::codigoCnes)
                .containsExactlyInAnyOrderElementsOf(cnes);
    }
}
