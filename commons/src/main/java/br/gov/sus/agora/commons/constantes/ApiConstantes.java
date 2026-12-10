package br.gov.sus.agora.commons.constantes;

/**
 * Constantes da API REST compartilhadas pelos microsserviços.
 */
public final class ApiConstantes {

    /** Prefixo de todas as rotas de negócio. */
    public static final String PREFIXO = "/api/v1";

    /** Base do campo {@code type} do ProblemDetail; cada erro acrescenta o seu slug. */
    public static final String BASE_TIPO_ERRO = "https://sus-agora/erros/";

    private ApiConstantes() {
    }

}
