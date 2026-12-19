package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeCriadaEvent;
import br.gov.sus.agora.unidades.domain.Unidade;
import org.springframework.stereotype.Component;

@Component
public class UnidadeEventoMapper {

    public UnidadeCriadaEvent paraEvento(Unidade unidade) {
        var evento = new UnidadeCriadaEvent(
                1,
                unidade.getId(),
                unidade.getCodigoCnes(),
                unidade.getNome(),
                unidade.getTipo().name(),
                unidade.getPorte() == null ? null : unidade.getPorte().name(),
                unidade.getLogradouro(),
                unidade.getNumero(),
                unidade.getBairro(),
                unidade.getMunicipio(),
                unidade.getCodigoIbge(),
                unidade.getUf(),
                unidade.getCep(),
                unidade.getLatitude(),
                unidade.getLongitude(),
                unidade.getTelefone(),
                unidade.getStatusOperacao().name(),
                unidade.isFunciona24h(),
                unidade.getOrigemDado().name(),
                unidade.getEspecialidades().stream()
                        .map(e -> new UnidadeCriadaEvent.EspecialidadeEvento(e.getCodigo(), e.getNome()))
                        .sorted(java.util.Comparator.comparing(UnidadeCriadaEvent.EspecialidadeEvento::codigo))
                        .toList(),
                unidade.getHorarios().stream()
                        .map(h -> new UnidadeCriadaEvent.HorarioEvento(
                                h.getDiaSemana().getValue(), h.getAbre().toString(), h.getFecha().toString()))
                        .toList(),
                unidade.getCreatedAt().toString(),
                unidade.getUpdatedAt().toString());
        return evento;
    }
}
