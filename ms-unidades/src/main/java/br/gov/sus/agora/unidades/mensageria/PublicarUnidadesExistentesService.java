package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.unidades.infra.UnidadeRepository;
import br.gov.sus.agora.commons.eventos.EventPublisher;
import br.gov.sus.agora.commons.eventos.EventoEnvelope;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicarUnidadesExistentesService {
    private final UnidadeRepository unidades;
    private final UnidadeEventoMapper mapper;
    private final EventPublisher publisher;

    public PublicarUnidadesExistentesService(UnidadeRepository unidades,
                                             UnidadeEventoMapper mapper,
                                             EventPublisher publisher) {
        this.unidades = unidades;
        this.mapper = mapper;
        this.publisher = publisher;
    }

    /** A transação mantém horários e especialidades lazy disponíveis durante a montagem do evento. */
    @Transactional(readOnly = true)
    public int publicarTodas() {
        var existentes = unidades.findAll();
        existentes.forEach(unidade -> {
            String tipo = "unidade.criada";
            publisher.publicar(tipo, new EventoEnvelope<>(UUID.randomUUID(), tipo, 1, Instant.now(), mapper.paraEvento(unidade)));
        });
        return existentes.size();
    }
}
