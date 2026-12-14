package br.gov.sus.agora.unidades.domain;

import br.gov.sus.agora.commons.erro.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TipoUnidadeTest {

    @ParameterizedTest
    @CsvSource({
            "UPA, I, true", "UPA, III, true", "UPA, IV, false", "UPA, , false",
            "UBS, I, true", "UBS, IV, true", "UBS, , false",
            "PS, , true", "PS, I, false"
    })
    void portePorTipo(TipoUnidade tipo, PorteUnidade porte, boolean valido) {
        assertThat(tipo.aceitaPorte(porte)).isEqualTo(valido);
    }

    @Test
    void unidadeRecusaPorteIncompativel() {
        assertThatThrownBy(() -> new Unidade("1234567", "UPA Centro", TipoUnidade.UPA, PorteUnidade.IV))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("IV");
    }

    @Test
    void horarioRecusaFechamentoAntesDaAbertura() {
        var unidade = new Unidade("1234567", "UBS Vila", TipoUnidade.UBS, PorteUnidade.I);

        assertThatThrownBy(() -> unidade.adicionarHorario(DayOfWeek.MONDAY, LocalTime.of(19, 0), LocalTime.of(7, 0)))
                .isInstanceOf(RegraNegocioException.class);
    }
}
