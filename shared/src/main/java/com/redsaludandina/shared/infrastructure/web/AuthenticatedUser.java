package com.redsaludandina.shared.infrastructure.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca el parámetro de un controlador que recibe el id del usuario autenticado.
 *
 * Se usa en los controladores (p. ej. {@code EpisodeQueryController}, {@code ClinicalHistoryController}).
 * Lo resuelve {@link AuthenticatedUserResolver}, registrado en {@link SecurityConfiguration}. Así los
 * controladores no leen el JWT ni encabezados directamente.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthenticatedUser {
}
