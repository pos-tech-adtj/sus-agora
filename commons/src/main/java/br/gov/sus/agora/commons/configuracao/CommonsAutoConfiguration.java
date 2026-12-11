package br.gov.sus.agora.commons.configuracao;

import java.time.Clock;

import br.gov.sus.agora.commons.erro.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Beans comuns a todos os serviços, registrados por autoconfiguração.
 * Qualquer serviço pode sobrescrever um bean declarando o seu próprio do mesmo tipo.
 */
@AutoConfiguration
public class CommonsAutoConfiguration {

    /** Relógio em UTC. Regras de tempo recebem {@link Clock} por injeção, o que permite testes com horário fixo. */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

}
