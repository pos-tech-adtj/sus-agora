package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.commons.eventos.UnidadeEvento;

public record UnidadeAlteradaEvent(String tipo, UnidadeEvento payload) {
}
