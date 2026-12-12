/**
 * Excepciones de aplicación y la unidad de trabajo (UnitOfWork).
 *
 * Interfaz con nombre "application" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: application"}.
 */
@NamedInterface("application")
package com.redsaludandina.shared.application;

import org.springframework.modulith.NamedInterface;
