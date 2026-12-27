package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.EventPublisher;
import br.gov.sus.agora.commons.eventos.EventoEnvelope;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.UUID;

@Component
public class UnidadeEventListener {
    private final EventPublisher publisher;

    public UnidadeEventListener(EventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aposCommit(UnidadeAlteradaEvent evento) {
        publisher.publicar(evento.tipo(), new EventoEnvelope<>(UUID.randomUUID(), evento.tipo(), 1,
                Instant.now(), evento.payload()));
    }
}
