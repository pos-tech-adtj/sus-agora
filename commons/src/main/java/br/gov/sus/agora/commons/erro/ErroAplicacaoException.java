package br.gov.sus.agora.commons.erro;

import org.springframework.http.HttpStatus;

/**
 * Erro de negócio convertido em ProblemDetail pelo {@link GlobalExceptionHandler}.
 * Cada subclasse fixa o status HTTP, o tipo (slug) e o título do erro.
 */
public abstract class ErroAplicacaoException extends RuntimeException {

    private final HttpStatus status;
    private final String tipo;
    private final String titulo;

    protected ErroAplicacaoException(HttpStatus status, String tipo, String titulo, String detalhe) {
        super(detalhe);
        this.status = status;
        this.tipo = tipo;
        this.titulo = titulo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

}
