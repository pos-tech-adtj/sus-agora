package br.gov.sus.agora.commons.constantes;

/**
 * Perfis de acesso (claim {@code perfil} do JWT emitido pelo ms-auth).
 */
public final class Perfis {

    /** Recepção da unidade: registra e movimenta fichas da própria unidade. */
    public static final String OPERADOR = "OPERADOR";

    /** Gestão: cadastra unidades e consulta fichas de qualquer unidade. */
    public static final String GESTOR = "GESTOR";

    private Perfis() {
    }

}
