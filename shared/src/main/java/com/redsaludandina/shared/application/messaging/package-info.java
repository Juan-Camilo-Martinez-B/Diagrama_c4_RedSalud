/**
 * Puertos de mensajería (outbox, inbox, bus de eventos) que usan los casos de uso.
 *
 * Interfaz con nombre "messaging" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: messaging"}.
 */
@NamedInterface("messaging")
package com.redsaludandina.shared.application.messaging;

import org.springframework.modulith.NamedInterface;
