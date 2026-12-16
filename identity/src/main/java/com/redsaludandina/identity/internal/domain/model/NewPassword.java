package com.redsaludandina.identity.internal.domain.model;

import com.redsaludandina.shared.domain.Require;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Contraseña elegida por el usuario, con las mismas reglas que el pool de Cognito. Se valida aquí para
 * responder igual exista o no el correo. No aparece en {@link #toString()}.
 */
public record NewPassword(String value) {

    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 256;
    private static final List<Pattern> REQUIRED = List.of(Pattern.compile("[A-Z]"), Pattern.compile("[a-z]"),
            Pattern.compile("[0-9]"), Pattern.compile("[^A-Za-z0-9\\s]"));

    public NewPassword {
        Require.notNull(value, "password");
        boolean validLength = value.length() >= MIN_LENGTH && value.length() <= MAX_LENGTH;
        String candidate = value;
        if (!validLength || !REQUIRED.stream().allMatch(rule -> rule.matcher(candidate).find())) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 12 caracteres, con mayúsculas, minúsculas, números y símbolos");
        }
    }

    @Override
    public String toString() {
        return "NewPassword[oculta]";
    }
}
