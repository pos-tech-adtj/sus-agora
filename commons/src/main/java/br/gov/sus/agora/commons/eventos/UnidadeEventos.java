package br.gov.sus.agora.commons.eventos;

/** Contrato público dos eventos de unidade publicados no RabbitMQ. */
public final class UnidadeEventos {
    public static final String EXCHANGE = "sus-agora.eventos";
    public static final String ROUTING_KEY_UNIDADE_CRIADA = "unidade.criada";
    public static final String QUEUE_UNIDADE_CRIADA = "sus-agora.lotacao.unidade-criada";

    private UnidadeEventos() {
    }
}
