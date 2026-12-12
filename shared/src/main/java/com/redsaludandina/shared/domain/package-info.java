/**
 * Bloques de construcción del dominio: AggregateRoot, DomainEvent, ClinicalId y reglas de negocio.
 *
 * Interfaz con nombre "domain" del núcleo compartido. Otro módulo solo puede usar este paquete si lo
 * declara en su {@code allowedDependencies} como {@code "shared :: domain"}.
 */
@NamedInterface("domain")
package com.redsaludandina.shared.domain;

import org.springframework.modulith.NamedInterface;
