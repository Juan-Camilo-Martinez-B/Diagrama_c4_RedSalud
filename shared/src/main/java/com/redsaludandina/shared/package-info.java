/**
 * Núcleo compartido (Shared Kernel). No es un contexto de negocio.
 *
 * Solo expone lo que varios módulos necesitan de verdad, separado en interfaces con nombre (ver el
 * package-info de cada subpaquete): bloques de dominio y aplicación, el Lenguaje Publicado (eventos) y la
 * infraestructura común de mensajería, outbox/inbox y web. Lo demás (configuración de AWS, cableado
 * interno) queda oculto. No puede depender de ningún módulo de negocio.
 */
@ApplicationModule(displayName = "Núcleo compartido", allowedDependencies = {})
package com.redsaludandina.shared;

import org.springframework.modulith.ApplicationModule;
