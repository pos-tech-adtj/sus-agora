package br.gov.sus.agora.unidades.application;

import br.gov.sus.agora.unidades.api.dto.UnidadeResponse;
import br.gov.sus.agora.unidades.domain.Especialidade;
import br.gov.sus.agora.unidades.domain.Unidade;
import org.springframework.stereotype.Component;

@Component
public class UnidadeMapper {
    public UnidadeResponse paraResponse(Unidade unidade) {
        return new UnidadeResponse(
            unidade.getId(), unidade.getCodigoCnes(), unidade.getNome(), unidade.getTipo(), unidade.getPorte(),
            new UnidadeResponse.Endereco(unidade.getLogradouro(), unidade.getNumero(), unidade.getBairro(),
                unidade.getMunicipio(), unidade.getCodigoIbge(), unidade.getUf(), unidade.getCep()),
            unidade.getLatitude(), unidade.getLongitude(), unidade.getTelefone(), unidade.getStatusOperacao(),
            unidade.isFunciona24h(), unidade.getOrigemDado(),
            unidade.getHorarios().stream().map(h -> new UnidadeResponse.Horario(
                h.getDiaSemana(), h.getAbre(), h.getFecha())).toList(),
            unidade.getEspecialidades().stream().map(Especialidade::getCodigo).sorted().toList(),
            unidade.getCreatedAt(), unidade.getUpdatedAt());
    }
}
