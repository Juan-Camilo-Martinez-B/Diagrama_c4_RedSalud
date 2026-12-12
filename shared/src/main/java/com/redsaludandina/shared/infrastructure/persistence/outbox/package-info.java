/**
 * Base JPA del outbox: cada módulo la extiende con su propia tabla en su propio esquema.
 *
 * Interfaz con nombre "outbox" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: outbox"}.
 */
@NamedInterface("outbox")
package com.redsaludandina.shared.infrastructure.persistence.outbox;

import org.springframework.modulith.NamedInterface;
