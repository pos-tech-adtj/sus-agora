package br.gov.sus.agora.commons.eventos;

import java.time.Instant;
import java.util.UUID;

/** Dados não pessoais necessários para projetar o estado de uma ficha. */
public record FichaEvento(
        UUID fichaId,
        UUID unidadeId,
        String statusAnterior,
        String statusNovo,
        Instant entradaEm,
        Instant inicioAtendimentoEm,
        String motivoEncerramento) {
}
