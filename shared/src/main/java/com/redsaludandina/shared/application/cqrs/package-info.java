/**
 * Contratos CQRS (Command, Query y sus handlers) que implementa cada módulo.
 *
 * Interfaz con nombre "cqrs" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: cqrs"}.
 */
@NamedInterface("cqrs")
package com.redsaludandina.shared.application.cqrs;

import org.springframework.modulith.NamedInterface;
