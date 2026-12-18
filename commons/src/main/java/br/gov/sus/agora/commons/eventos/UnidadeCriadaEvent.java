package br.gov.sus.agora.commons.eventos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Contrato versionado e independente das entidades JPA do ms-unidades. */
public record UnidadeCriadaEvent(
        int versao,
        UUID unidadeId,
        String codigoCnes,
        String nome,
        String tipo,
        String porte,
        String logradouro,
        String numero,
        String bairro,
        String municipio,
        String codigoIbge,
        String uf,
        String cep,
        BigDecimal latitude,
        BigDecimal longitude,
        String telefone,
        String statusOperacao,
        boolean funciona24h,
        String origemDado,
        List<EspecialidadeEvento> especialidades,
        List<HorarioEvento> horarios,
        String createdAt,
        String updatedAt) {

    public record EspecialidadeEvento(String codigo, String nome) {
    }

    /** diaSemana usa ISO-8601: 1=segunda-feira ... 7=domingo. */
    public record HorarioEvento(int diaSemana, String abre, String fecha) {
    }
}
