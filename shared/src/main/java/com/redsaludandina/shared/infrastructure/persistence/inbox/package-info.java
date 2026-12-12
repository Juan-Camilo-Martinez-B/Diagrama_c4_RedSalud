/**
 * Base JPA del inbox (idempotencia del consumidor): cada módulo la extiende en su esquema.
 *
 * Interfaz con nombre "inbox" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: inbox"}.
 */
@NamedInterface("inbox")
package com.redsaludandina.shared.infrastructure.persistence.inbox;

import org.springframework.modulith.NamedInterface;
