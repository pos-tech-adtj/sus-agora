package br.gov.sus.agora.lotacao.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeEventos;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.MessageConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
public class RabbitEventosConfig {
    @Bean TopicExchange susEventosExchange() {
        return new TopicExchange(UnidadeEventos.EXCHANGE, true, false);
    }
    @Bean DirectExchange susEventosDlx() {
        return new DirectExchange(UnidadeEventos.EXCHANGE_DLX, true, false);
    }
    @Bean Queue lotacaoUnidades() {
        return QueueBuilder.durable(UnidadeEventos.QUEUE_UNIDADES)
                .deadLetterExchange(UnidadeEventos.EXCHANGE_DLX)
                .deadLetterRoutingKey(UnidadeEventos.QUEUE_UNIDADES_DLT).build();
    }
    @Bean Queue lotacaoFichas() {
        return QueueBuilder.durable(UnidadeEventos.QUEUE_FICHAS)
                .deadLetterExchange(UnidadeEventos.EXCHANGE_DLX)
                .deadLetterRoutingKey(UnidadeEventos.QUEUE_FICHAS_DLT).build();
    }
    @Bean Queue lotacaoUnidadesDlq() { return QueueBuilder.durable(UnidadeEventos.QUEUE_UNIDADES_DLT).build(); }
    @Bean Queue lotacaoFichasDlq() { return QueueBuilder.durable(UnidadeEventos.QUEUE_FICHAS_DLT).build(); }
    @Bean Binding bindUnidades(@Qualifier("lotacaoUnidades") Queue lotacaoUnidades, TopicExchange susEventosExchange) {
        return BindingBuilder.bind(lotacaoUnidades).to(susEventosExchange).with("unidade.#");
    }
    @Bean Binding bindFichas(@Qualifier("lotacaoFichas") Queue lotacaoFichas, TopicExchange susEventosExchange) {
        return BindingBuilder.bind(lotacaoFichas).to(susEventosExchange).with("ficha.#");
    }
    @Bean Binding bindUnidadesDlq(@Qualifier("lotacaoUnidadesDlq") Queue lotacaoUnidadesDlq, DirectExchange susEventosDlx) {
        return BindingBuilder.bind(lotacaoUnidadesDlq).to(susEventosDlx).with(UnidadeEventos.QUEUE_UNIDADES_DLT);
    }
    @Bean Binding bindFichasDlq(@Qualifier("lotacaoFichasDlq") Queue lotacaoFichasDlq, DirectExchange susEventosDlx) {
        return BindingBuilder.bind(lotacaoFichasDlq).to(susEventosDlx).with(UnidadeEventos.QUEUE_FICHAS_DLT);
    }
    @Bean MessageConverter rabbitJsonMessageConverter(ObjectMapper eventosObjectMapper) {
        return new org.springframework.amqp.support.converter.Jackson2JsonMessageConverter(
                eventosObjectMapper, "br.gov.sus.agora.commons.eventos");
    }
}
