package br.gov.sus.agora.commons.eventos;

/** Contrato público dos eventos de unidade publicados no RabbitMQ. */
public final class UnidadeEventos {
    public static final String EXCHANGE = "sus.eventos";
    public static final String EXCHANGE_DLX = "sus.eventos.dlx";
    public static final String ROUTING_KEY_UNIDADE_CRIADA = "unidade.criada";
    public static final String ROUTING_KEY_UNIDADE_ATUALIZADA = "unidade.atualizada";
    public static final String ROUTING_KEY_FICHA_ABERTA = "ficha.aberta";
    public static final String ROUTING_KEY_FICHA_ATENDIMENTO_INICIADO = "ficha.atendimento-iniciado";
    public static final String ROUTING_KEY_FICHA_ENCERRADA = "ficha.encerrada";
    public static final String QUEUE_UNIDADES = "lotacao.unidades";
    public static final String QUEUE_FICHAS = "lotacao.fichas";
    public static final String QUEUE_UNIDADES_DLT = "lotacao.unidades.dlq";
    public static final String QUEUE_FICHAS_DLT = "lotacao.fichas.dlq";

    private UnidadeEventos() {
    }
}
