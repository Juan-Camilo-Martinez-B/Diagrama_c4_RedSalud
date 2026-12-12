/**
 * Implementaciones del bus y del relay del outbox que cada módulo cablea en su configuración.
 *
 * Interfaz con nombre "messaging-infrastructure" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: messaging-infrastructure"}.
 */
@NamedInterface("messaging-infrastructure")
package com.redsaludandina.shared.infrastructure.messaging;

import org.springframework.modulith.NamedInterface;
