package br.gov.sus.agora.lotacao.mensageria;

import br.gov.sus.agora.commons.eventos.EventoEnvelope;
import br.gov.sus.agora.commons.eventos.UnidadeEvento;
import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Time;
import java.time.LocalTime;
import java.util.Map;

@Component
public class UnidadeCriadaListener {
    private static final Map<String, Integer> DIAS = Map.of("SEGUNDA", 1, "TERCA", 2, "QUARTA", 3,
            "QUINTA", 4, "SEXTA", 5, "SABADO", 6, "DOMINGO", 7);
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public UnidadeCriadaListener(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @RabbitListener(queues = UnidadeEventos.QUEUE_UNIDADES)
    @Transactional
    public void receber(EventoEnvelope<?> envelope) {
        if (envelope.versao() != 1 || !envelope.tipo().startsWith("unidade.")) {
            throw new IllegalArgumentException("Envelope de unidade inválido ou versão não suportada.");
        }
        UnidadeEvento evento = mapper.convertValue(envelope.payload(), UnidadeEvento.class);
        if (evento.unidadeId() == null || evento.codigoCnes() == null || evento.nome() == null
                || evento.latitude() == null || evento.longitude() == null) {
            throw new IllegalArgumentException("Payload unidade inválido.");
        }
        jdbc.update("""
                INSERT INTO unidade_replica (id, codigo_cnes, nome, tipo, porte, municipio, uf,
                    latitude, longitude, status_operacao, funciona_24h, recebido_em)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now())
                ON CONFLICT (id) DO UPDATE SET codigo_cnes=EXCLUDED.codigo_cnes, nome=EXCLUDED.nome,
                    tipo=EXCLUDED.tipo, porte=EXCLUDED.porte, municipio=EXCLUDED.municipio, uf=EXCLUDED.uf,
                    latitude=EXCLUDED.latitude, longitude=EXCLUDED.longitude,
                    status_operacao=EXCLUDED.status_operacao, funciona_24h=EXCLUDED.funciona_24h,
                    recebido_em=now()
                """, evento.unidadeId(), evento.codigoCnes(), evento.nome(), evento.tipo(), evento.porte(),
                evento.municipio(), evento.uf(), evento.latitude(), evento.longitude(), evento.statusOperacao(),
                evento.funciona24h());

        jdbc.update("DELETE FROM unidade_replica_especialidade WHERE unidade_id = ?", evento.unidadeId());
        for (String codigo : evento.especialidades()) {
            jdbc.update("INSERT INTO unidade_replica_especialidade (unidade_id, codigo) VALUES (?, ?)",
                    evento.unidadeId(), codigo);
        }
        jdbc.update("DELETE FROM unidade_replica_horario WHERE unidade_id = ?", evento.unidadeId());
        evento.horarios().forEach((dia, turnos) -> {
            Integer numeroDia = DIAS.get(dia);
            if (numeroDia == null) throw new IllegalArgumentException("Dia da semana inválido: " + dia);
            for (String turno : turnos) {
                String[] intervalo = turno.split("-", -1);
                if (intervalo.length != 2) throw new IllegalArgumentException("Intervalo de horário inválido.");
                jdbc.update("INSERT INTO unidade_replica_horario (unidade_id, dia_semana, abre, fecha) VALUES (?, ?, ?, ?)",
                        evento.unidadeId(), numeroDia, Time.valueOf(LocalTime.parse(intervalo[0])),
                        Time.valueOf(LocalTime.parse(intervalo[1])));
            }
        });
    }
}
