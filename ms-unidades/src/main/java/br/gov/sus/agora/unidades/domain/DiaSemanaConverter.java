package br.gov.sus.agora.unidades.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.DayOfWeek;

/** Grava o dia da semana como smallint ISO 8601 (1 = segunda ... 7 = domingo). */
@Converter
public class DiaSemanaConverter implements AttributeConverter<DayOfWeek, Short> {

    @Override
    public Short convertToDatabaseColumn(DayOfWeek dia) {
        return dia == null ? null : (short) dia.getValue();
    }

    @Override
    public DayOfWeek convertToEntityAttribute(Short valor) {
        return valor == null ? null : DayOfWeek.of(valor);
    }
}
