package br.gov.sus.agora.unidades.api;

import br.gov.sus.agora.commons.erro.ErroAplicacaoException;
import org.springframework.http.HttpStatus;

class ParametrosInvalidosException extends ErroAplicacaoException {
    ParametrosInvalidosException(String detalhe) {
        super(HttpStatus.BAD_REQUEST, "requisicao-invalida", "Requisição inválida", detalhe);
    }
}
