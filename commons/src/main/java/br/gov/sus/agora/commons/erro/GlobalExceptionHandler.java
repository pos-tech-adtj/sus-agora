package br.gov.sus.agora.commons.erro;

import java.net.URI;

import br.gov.sus.agora.commons.constantes.ApiConstantes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte exceções em {@link ProblemDetail} (RFC 7807) em todos os serviços.
 * <p>
 * Estender {@link ResponseEntityExceptionHandler} já cobre os 400 do Spring MVC
 * (corpo ilegível, Bean Validation, parâmetro malformado) e o 404 de rota inexistente.
 * Mensagens de 401 e 500 são genéricas de propósito, para não vazar detalhes internos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ErroAplicacaoException.class)
    public ProblemDetail tratarErroAplicacao(ErroAplicacaoException ex) {
        return problema(ex.getStatus(), ex.getTipo(), ex.getTitulo(), ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail tratarNaoAutenticado(AuthenticationException ex) {
        return problema(HttpStatus.UNAUTHORIZED, "nao-autenticado", "Não autenticado",
                "Token ausente, inválido ou expirado.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail tratarAcessoNegado(AccessDeniedException ex) {
        return problema(HttpStatus.FORBIDDEN, "acesso-negado", "Acesso negado",
                "Perfil sem permissão para esta operação.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail tratarErroInesperado(Exception ex) {
        log.error("Erro não tratado", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "erro-interno", "Erro interno",
                "Ocorreu um erro inesperado.");
    }

    private ProblemDetail problema(HttpStatus status, String tipo, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setType(URI.create(ApiConstantes.BASE_TIPO_ERRO + tipo));
        problema.setTitle(titulo);
        return problema;
    }

}
