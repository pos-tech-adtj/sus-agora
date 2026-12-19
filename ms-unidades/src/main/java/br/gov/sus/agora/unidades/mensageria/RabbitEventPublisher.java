package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.EventPublisher;
import br.gov.sus.agora.commons.eventos.EventoEnvelope;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitEventPublisher implements EventPublisher {
    private final RabbitTemplate rabbitTemplate;

    public RabbitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publicar(String routingKey, EventoEnvelope<?> evento) {
        rabbitTemplate.convertAndSend("sus.eventos", routingKey, evento);
    }
}
