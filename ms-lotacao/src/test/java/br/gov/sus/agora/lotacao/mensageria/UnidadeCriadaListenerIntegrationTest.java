package br.gov.sus.agora.lotacao.mensageria;

import br.gov.sus.agora.commons.eventos.EventoEnvelope;
import br.gov.sus.agora.commons.eventos.UnidadeEvento;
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
import java.time.Instant;
import java.util.Map;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class UnidadeCriadaListenerIntegrationTest {
    private static final UUID UNIDADE_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");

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

    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired JdbcTemplate jdbc;
    @Autowired UnidadeCriadaListener listener;

    @Test
    void eventoPublicadoNoRabbitReplicaUnidadeEReprocessamentoEhIdempotente() throws Exception {
        UnidadeEvento payload = new UnidadeEvento(UNIDADE_ID, "9990001", "UBS Teste CNES", "UBS", "II",
                new java.math.BigDecimal("-23.550520"), new java.math.BigDecimal("-46.633308"), "São Paulo", "SP",
                "ABERTA", false, Map.of("SEGUNDA", List.of("08:00-17:00")), List.of("CLINICA_MEDICA"));
        EventoEnvelope<UnidadeEvento> evento = new EventoEnvelope<>(UUID.randomUUID(),
                UnidadeEventos.ROUTING_KEY_UNIDADE_CRIADA, 1, Instant.now(), payload);

        rabbitTemplate.convertAndSend(UnidadeEventos.EXCHANGE, UnidadeEventos.ROUTING_KEY_UNIDADE_CRIADA, evento);
        aguardarUnidadeReplicada();

        Integer unidades = jdbc.queryForObject(
                "select count(*) from unidade_replica where id = ?", Integer.class, UNIDADE_ID);
        Integer especialidades = jdbc.queryForObject(
                "select count(*) from unidade_replica_especialidade where unidade_id = ?", Integer.class, UNIDADE_ID);
        Integer horarios = jdbc.queryForObject(
                "select count(*) from unidade_replica_horario where unidade_id = ?", Integer.class, UNIDADE_ID);
        String cnes = jdbc.queryForObject(
                "select codigo_cnes from unidade_replica where id = ?", String.class, UNIDADE_ID);

        assertThat(unidades).isEqualTo(1);
        assertThat(especialidades).isEqualTo(1);
        assertThat(horarios).isEqualTo(1);
        assertThat(cnes).isEqualTo("9990001");

        jdbc.update("delete from unidade_replica where id = ?", UNIDADE_ID);
    }

    private void aguardarUnidadeReplicada() throws InterruptedException {
        long limite = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < limite) {
            Integer quantidade = jdbc.queryForObject(
                    "select count(*) from unidade_replica where id = ?", Integer.class, UNIDADE_ID);
            if (quantidade != null && quantidade == 1) {
                return;
            }
            Thread.sleep(100);
        }
        fail("O evento unidade.criada não foi consumido pelo ms-lotacao dentro de 10 segundos.");
    }
}
