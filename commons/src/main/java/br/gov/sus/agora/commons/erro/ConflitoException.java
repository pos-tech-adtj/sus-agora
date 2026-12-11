package br.gov.sus.agora.commons.erro;

import org.springframework.http.HttpStatus;

/** 409: duplicidade ou estado atual impede a operação (ex.: transição de status inválida). */
public class ConflitoException extends ErroAplicacaoException {

    public ConflitoException(String detalhe) {
        super(HttpStatus.CONFLICT, "conflito", "Conflito", detalhe);
    }

}
