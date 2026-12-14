package br.gov.sus.agora.auth.api.dto;

import br.gov.sus.agora.auth.domain.Perfil;

import java.util.UUID;

public record LoginResponse(
        String accessToken,
        long expiresIn,
        Perfil perfil,
        UUID unidadeId
) {
}
