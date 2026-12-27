package br.gov.sus.agora.commons.eventos;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Snapshot não pessoal dos dados públicos/operacionais de uma unidade. */
public record UnidadeEvento(
        UUID unidadeId,
        String codigoCnes,
        String nome,
        String tipo,
        String porte,
        BigDecimal latitude,
        BigDecimal longitude,
        String municipio,
        String uf,
        String statusOperacao,
        boolean funciona24h,
        Map<String, List<String>> horarios,
        List<String> especialidades) {

    public UnidadeEvento {
        horarios = horarios == null ? Map.of() : horarios.entrySet().stream()
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, e -> List.copyOf(e.getValue())));
        especialidades = especialidades == null ? List.of() : List.copyOf(especialidades);
    }
}
