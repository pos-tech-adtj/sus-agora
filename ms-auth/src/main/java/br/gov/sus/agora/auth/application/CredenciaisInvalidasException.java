package br.gov.sus.agora.auth.application;

/** Exceção genérica para não revelar se o username existe ou se a conta está inativa. */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("Usuário ou senha inválidos.");
    }
}
