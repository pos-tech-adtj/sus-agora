package br.gov.sus.agora.commons.erro;

import org.springframework.http.HttpStatus;

/** 422: a requisição está bem formada, mas viola uma regra de negócio. */
public class RegraNegocioException extends ErroAplicacaoException {

    public RegraNegocioException(String detalhe) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "regra-negocio", "Regra de negócio violada", detalhe);
    }

}
