package br.gov.sus.agora.commons.erro;

import org.springframework.http.HttpStatus;

/** 404: o recurso pedido não existe. */
public class RecursoNaoEncontradoException extends ErroAplicacaoException {

    public RecursoNaoEncontradoException(String detalhe) {
        super(HttpStatus.NOT_FOUND, "recurso-nao-encontrado", "Recurso não encontrado", detalhe);
    }

}
