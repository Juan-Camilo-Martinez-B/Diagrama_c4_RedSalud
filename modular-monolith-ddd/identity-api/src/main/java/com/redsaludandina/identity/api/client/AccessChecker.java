package com.redsaludandina.identity.api.client;

/** Contrato publicado de Identidad. Quien lo llama no ve el dominio ni la persistencia de ese servicio. */
public interface AccessChecker {

    /** Termina sin error si la política autoriza. Lanza si el acceso se niega o Identidad no responde. */
    void check(AccessRequest request);
}
