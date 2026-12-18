package br.gov.sus.agora.lotacao.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeCriadaEvent;
import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalTime;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UnidadeCriadaListener {
    private static final String UPSERT_UNIDADE = """
            INSERT INTO unidade_replica (
                id, codigo_cnes, nome, tipo, porte, logradouro, numero, bairro, municipio,
                codigo_ibge, uf, cep, latitude, longitude, telefone, status_operacao,
                funciona_24h, origem_dado, unidade_criada_em, unidade_atualizada_em, recebido_em
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now())
            ON CONFLICT (id) DO UPDATE SET
                codigo_cnes = EXCLUDED.codigo_cnes,
                nome = EXCLUDED.nome,
                tipo = EXCLUDED.tipo,
                porte = EXCLUDED.porte,
                logradouro = EXCLUDED.logradouro,
                numero = EXCLUDED.numero,
                bairro = EXCLUDED.bairro,
                municipio = EXCLUDED.municipio,
                codigo_ibge = EXCLUDED.codigo_ibge,
                uf = EXCLUDED.uf,
                cep = EXCLUDED.cep,
                latitude = EXCLUDED.latitude,
                longitude = EXCLUDED.longitude,
                telefone = EXCLUDED.telefone,
                status_operacao = EXCLUDED.status_operacao,
                funciona_24h = EXCLUDED.funciona_24h,
                origem_dado = EXCLUDED.origem_dado,
                unidade_criada_em = EXCLUDED.unidade_criada_em,
                unidade_atualizada_em = EXCLUDED.unidade_atualizada_em,
                recebido_em = now()
            """;

    private final JdbcTemplate jdbc;

    public UnidadeCriadaListener(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @RabbitListener(queues = UnidadeEventos.QUEUE_UNIDADE_CRIADA)
    @Transactional
    public void receber(UnidadeCriadaEvent evento) {
        validar(evento);
        jdbc.update(UPSERT_UNIDADE,
                evento.unidadeId(), evento.codigoCnes(), evento.nome(), evento.tipo(), evento.porte(),
                evento.logradouro(), evento.numero(), evento.bairro(), evento.municipio(),
                evento.codigoIbge(), evento.uf(), evento.cep(), evento.latitude(), evento.longitude(),
                evento.telefone(), evento.statusOperacao(), evento.funciona24h(), evento.origemDado(),
                Timestamp.from(Instant.parse(evento.createdAt())),
                Timestamp.from(Instant.parse(evento.updatedAt())));

        jdbc.update("DELETE FROM unidade_replica_especialidade WHERE unidade_id = ?", evento.unidadeId());
        for (var especialidade : evento.especialidades()) {
            jdbc.update("""
                    INSERT INTO unidade_replica_especialidade (unidade_id, codigo, nome)
                    VALUES (?, ?, ?)
                    ON CONFLICT (unidade_id, codigo) DO UPDATE SET nome = EXCLUDED.nome
                    """, evento.unidadeId(), especialidade.codigo(), especialidade.nome());
        }

        jdbc.update("DELETE FROM unidade_replica_horario WHERE unidade_id = ?", evento.unidadeId());
        for (var horario : evento.horarios()) {
            jdbc.update("""
                    INSERT INTO unidade_replica_horario (unidade_id, dia_semana, abre, fecha)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT (unidade_id, dia_semana, abre) DO UPDATE SET fecha = EXCLUDED.fecha
                    """, evento.unidadeId(), horario.diaSemana(),
                    Time.valueOf(LocalTime.parse(horario.abre())), Time.valueOf(LocalTime.parse(horario.fecha())));
        }
    }

    private void validar(UnidadeCriadaEvent evento) {
        if (evento == null || evento.versao() != 1 || evento.unidadeId() == null
                || evento.codigoCnes() == null || evento.nome() == null
                || evento.latitude() == null || evento.longitude() == null
                || evento.especialidades() == null || evento.horarios() == null
                || evento.createdAt() == null || evento.updatedAt() == null) {
            throw new IllegalArgumentException("Evento unidade.criada inválido ou versão não suportada.");
        }
    }
}
