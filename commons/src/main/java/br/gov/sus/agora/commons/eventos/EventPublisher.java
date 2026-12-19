package br.gov.sus.agora.commons.eventos;

/** Publica um envelope de evento sob sua routing key. */
public interface EventPublisher {
    void publicar(String routingKey, EventoEnvelope<?> evento);
}
