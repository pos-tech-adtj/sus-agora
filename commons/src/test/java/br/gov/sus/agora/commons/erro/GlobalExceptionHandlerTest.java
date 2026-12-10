package br.gov.sus.agora.commons.erro;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void recursoNaoEncontradoViraProblemDetail404() {
        ProblemDetail problema = handler.tratarErroAplicacao(new RecursoNaoEncontradoException("Ficha não existe"));

        assertThat(problema.getStatus()).isEqualTo(404);
        assertThat(problema.getType()).isEqualTo(URI.create("https://sus-agora/erros/recurso-nao-encontrado"));
        assertThat(problema.getTitle()).isEqualTo("Recurso não encontrado");
        assertThat(problema.getDetail()).isEqualTo("Ficha não existe");
    }

    @Test
    void conflitoViraProblemDetail409() {
        ProblemDetail problema = handler.tratarErroAplicacao(new ConflitoException("Ficha já encerrada"));

        assertThat(problema.getStatus()).isEqualTo(409);
        assertThat(problema.getType()).isEqualTo(URI.create("https://sus-agora/erros/conflito"));
    }

    @Test
    void regraDeNegocioViraProblemDetail422() {
        ProblemDetail problema = handler.tratarErroAplicacao(new RegraNegocioException("Latitude fora do intervalo"));

        assertThat(problema.getStatus()).isEqualTo(422);
        assertThat(problema.getType()).isEqualTo(URI.create("https://sus-agora/erros/regra-negocio"));
    }

    @Test
    void naoAutenticadoViraProblemDetail401SemVazarMensagemInterna() {
        ProblemDetail problema = handler.tratarNaoAutenticado(new BadCredentialsException("senha incorreta do usuario x"));

        assertThat(problema.getStatus()).isEqualTo(401);
        assertThat(problema.getDetail()).doesNotContain("senha");
    }

    @Test
    void acessoNegadoViraProblemDetail403() {
        ProblemDetail problema = handler.tratarAcessoNegado(new AccessDeniedException("negado"));

        assertThat(problema.getStatus()).isEqualTo(403);
        assertThat(problema.getType()).isEqualTo(URI.create("https://sus-agora/erros/acesso-negado"));
    }

}
