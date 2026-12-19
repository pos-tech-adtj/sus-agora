package br.gov.sus.agora.unidades.domain;

import java.util.EnumSet;
import java.util.Set;

public enum TipoUnidade {

    UPA(EnumSet.of(PorteUnidade.I, PorteUnidade.II, PorteUnidade.III)),
    UBS(EnumSet.of(PorteUnidade.I, PorteUnidade.II, PorteUnidade.III, PorteUnidade.IV, PorteUnidade.V)),
    /** Pronto-socorro: não tem porte oficial. */
    PS(EnumSet.noneOf(PorteUnidade.class));

    private final Set<PorteUnidade> portesValidos;

    TipoUnidade(Set<PorteUnidade> portesValidos) {
        this.portesValidos = portesValidos;
    }

    /** UPA de I a III, UBS de I a V, PS sem porte. */
    public boolean aceitaPorte(PorteUnidade porte) {
        return porte == null ? portesValidos.isEmpty() : portesValidos.contains(porte);
    }
}
