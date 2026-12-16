package com.redsaludandina.identity.internal.domain.model;

import com.redsaludandina.shared.domain.Require;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Registro pendiente de confirmar por correo.
 *
 * El id lo genera el servidor y nunca lo elige quien se registra: al confirmar pasa a ser el id del paciente,
 * y un paciente lee la historia que lleva su id.
 */
public record SignUp(String id, EmailAddress email, Instant requestedAt) {

    private static final Pattern GENERATED_ID = Pattern.compile("pac-[0-9a-f]{32}");

    public SignUp {
        requireGenerated(id);
        Require.notNull(email, "email");
        Require.notNull(requestedAt, "requestedAt");
    }

    public static String newId() {
        return "pac-" + UUID.randomUUID().toString().replace("-", "");
    }

    /** Rechaza ids que no salieron de {@link #newId()}, como los de los usuarios de ejemplo. */
    public static String requireGenerated(String id) {
        if (!GENERATED_ID.matcher(Require.text(id, "signUpId")).matches()) {
            throw new IllegalArgumentException("El id de registro no es válido");
        }
        return id;
    }

    /** Perfil que obtiene al confirmar: siempre paciente. El personal clínico no se registra solo. */
    public User toPatient() {
        return new User(id, Role.PATIENT, new AccessAttributes(null, null, Set.of()));
    }
}
