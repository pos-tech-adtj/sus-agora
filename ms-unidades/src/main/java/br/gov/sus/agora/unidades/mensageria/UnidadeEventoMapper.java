package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeEvento;
import br.gov.sus.agora.unidades.domain.Unidade;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class UnidadeEventoMapper {
    private static final List<String> DIAS = List.of("", "SEGUNDA", "TERCA", "QUARTA", "QUINTA", "SEXTA", "SABADO", "DOMINGO");

    public UnidadeEvento paraEvento(Unidade unidade) {
        Map<String, List<String>> horarios = unidade.getHorarios().stream().collect(Collectors.groupingBy(
                h -> DIAS.get(h.getDiaSemana().getValue()),
                Collectors.mapping(h -> h.getAbre() + "-" + h.getFecha(), Collectors.toList())));
        return new UnidadeEvento(unidade.getId(), unidade.getCodigoCnes(), unidade.getNome(),
                unidade.getTipo().name(), unidade.getPorte() == null ? null : unidade.getPorte().name(),
                unidade.getLatitude(), unidade.getLongitude(), unidade.getMunicipio(), unidade.getUf(),
                unidade.getStatusOperacao().name(), unidade.isFunciona24h(), horarios,
                unidade.getEspecialidades().stream().map(e -> e.getCodigo()).sorted().toList());
    }
}
