/**
 * Contrato publicado del módulo de Identidad: AccessChecker y AccessRequest.
 *
 * Interfaz con nombre "client": es lo único de Identidad que otro módulo puede usar, declarándolo como
 * {@code "identity :: client"}. Vive en su propio JAR (identity-api) para que quien lo use no arrastre el
 * interior de Identidad.
 */
@NamedInterface("client")
package com.redsaludandina.identity.api.client;

import org.springframework.modulith.NamedInterface;
