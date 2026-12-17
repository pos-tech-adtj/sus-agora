package br.gov.sus.agora.unidades.api.dto;

import br.gov.sus.agora.unidades.domain.OrigemDado;
import br.gov.sus.agora.unidades.domain.PorteUnidade;
import br.gov.sus.agora.unidades.domain.StatusOperacao;
import br.gov.sus.agora.unidades.domain.TipoUnidade;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record UnidadeResponse(
    UUID id, String codigoCnes, String nome, TipoUnidade tipo, PorteUnidade porte,
    Endereco endereco, BigDecimal latitude, BigDecimal longitude, String telefone,
    StatusOperacao statusOperacao, boolean funciona24h, OrigemDado origemDado,
    List<Horario> horarios, List<String> especialidades, Instant createdAt, Instant updatedAt
) {
    public record Endereco(String logradouro, String numero, String bairro, String municipio,
                           String codigoIbge, String uf, String cep) {
    }

    public record Horario(DayOfWeek diaSemana, LocalTime abre, LocalTime fecha) {
    }
}
