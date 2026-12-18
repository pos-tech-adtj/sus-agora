package br.gov.sus.agora.unidades.api.dto;

import br.gov.sus.agora.unidades.domain.OrigemDado;
import br.gov.sus.agora.unidades.domain.PorteUnidade;
import br.gov.sus.agora.unidades.domain.StatusOperacao;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record UnidadeRequest(@NotBlank @Pattern(regexp = "[0-9]{7}") String codigoCnes,
                             @NotBlank @Size(max = 150) String nome, @NotNull TipoUnidade tipo, PorteUnidade porte,
                             @NotNull @Valid Endereco endereco,
                             @NotNull @DecimalMin(value = "-90", groups = CoordenadasValidas.class) @DecimalMax(value = "90", groups = CoordenadasValidas.class) BigDecimal latitude,
                             @NotNull @DecimalMin(value = "-180", groups = CoordenadasValidas.class) @DecimalMax(value = "180", groups = CoordenadasValidas.class) BigDecimal longitude,
                             @Size(max = 20) String telefone, @NotNull StatusOperacao statusOperacao,
                             @NotNull Boolean funciona24h, @NotNull OrigemDado origemDado,
                             @NotNull List<@NotNull @Valid Horario> horarios,
                             @NotNull List<@NotBlank @Size(max = 40) @Pattern(regexp = "[A-Z][A-Z0-9_]*") String> especialidades) {
    public interface CoordenadasValidas {
    }

    public record Endereco(@NotBlank @Size(max = 150) String logradouro, @Size(max = 10) String numero,
                           @Size(max = 80) String bairro, @NotBlank @Size(max = 80) String municipio,
                           @NotBlank @Pattern(regexp = "[0-9]{7}") String codigoIbge,
                           @NotBlank @Pattern(regexp = "[A-Z]{2}") String uf,
                           @Pattern(regexp = "[0-9]{8}") String cep) {
    }

    public record Horario(@NotNull DayOfWeek diaSemana, @NotNull LocalTime abre, @NotNull LocalTime fecha) {
    }
}
