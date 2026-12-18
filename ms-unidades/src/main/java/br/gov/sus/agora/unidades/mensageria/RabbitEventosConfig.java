package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitEventosConfig {

    @Bean
    TopicExchange susAgoraEventosExchange() {
        return new TopicExchange(UnidadeEventos.EXCHANGE, true, false);
    }

    @Bean
    Queue filaUnidadeCriadaLotacao() {
        return QueueBuilder.durable(UnidadeEventos.QUEUE_UNIDADE_CRIADA).build();
    }

    @Bean
    Binding vinculoUnidadeCriadaLotacao(Queue filaUnidadeCriadaLotacao, TopicExchange susAgoraEventosExchange) {
        return BindingBuilder.bind(filaUnidadeCriadaLotacao)
                .to(susAgoraEventosExchange)
                .with(UnidadeEventos.ROUTING_KEY_UNIDADE_CRIADA);
    }

    @Bean
    MessageConverter rabbitJsonMessageConverter() {
        return new JacksonJsonMessageConverter("br.gov.sus.agora.commons.eventos");
    }
}
