/**
 * Lenguaje Publicado: los únicos eventos que cruzan de un módulo a otro.
 *
 * Interfaz con nombre "events" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: events"}.
 */
@NamedInterface("events")
package com.redsaludandina.shared.event;

import org.springframework.modulith.NamedInterface;
