package br.gov.sus.agora.commons.eventos;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Envelope comum para eventos publicados no RabbitMQ. */
public record EventoEnvelope<T>(UUID eventId, String tipo, int versao, Instant ocorridoEm, T payload) {

    public EventoEnvelope {
        Objects.requireNonNull(eventId, "eventId é obrigatório");
        Objects.requireNonNull(tipo, "tipo é obrigatório");
        Objects.requireNonNull(ocorridoEm, "ocorridoEm é obrigatório");
        Objects.requireNonNull(payload, "payload é obrigatório");
        if (versao < 1) {
            throw new IllegalArgumentException("versao deve ser maior ou igual a 1");
        }
    }
}
