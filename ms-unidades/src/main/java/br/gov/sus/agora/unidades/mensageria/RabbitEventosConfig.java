package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.MessageConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitEventosConfig {
    @Bean
    TopicExchange susEventosExchange() {
        return new TopicExchange(UnidadeEventos.EXCHANGE, true, false);
    }

    @Bean
    Queue filaUnidadesLotacao() {
        return QueueBuilder.durable(UnidadeEventos.QUEUE_UNIDADES).build();
    }

    @Bean
    Binding vinculoUnidadesLotacao(Queue filaUnidadesLotacao, TopicExchange susEventosExchange) {
        return BindingBuilder.bind(filaUnidadesLotacao).to(susEventosExchange).with("unidade.#");
    }

    @Bean
    MessageConverter rabbitJsonMessageConverter(ObjectMapper eventosObjectMapper) {
        return new org.springframework.amqp.support.converter.Jackson2JsonMessageConverter(
                eventosObjectMapper, "br.gov.sus.agora.commons.eventos");
    }
}
