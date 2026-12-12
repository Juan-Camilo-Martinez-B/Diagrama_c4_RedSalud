/**
 * Piezas web comunes: usuario autenticado, cabeceras y manejo de errores.
 *
 * Interfaz con nombre "web" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: web"}.
 */
@NamedInterface("web")
package com.redsaludandina.shared.infrastructure.web;

import org.springframework.modulith.NamedInterface;
