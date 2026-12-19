package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeCriadaEvent;
import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class UnidadeCriadaPublisher {
    private final RabbitTemplate rabbitTemplate;

    public UnidadeCriadaPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publicar(UnidadeCriadaEvent evento) {
        rabbitTemplate.convertAndSend(
                UnidadeEventos.EXCHANGE,
                UnidadeEventos.ROUTING_KEY_UNIDADE_CRIADA,
                evento);
    }
}
