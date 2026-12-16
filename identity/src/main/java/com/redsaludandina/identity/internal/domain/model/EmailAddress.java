package com.redsaludandina.identity.internal.domain.model;

import com.redsaludandina.shared.domain.Require;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Correo de una cuenta, en minúsculas. La forma se revisa por encima: que exista y sea de quien se registra
 * lo demuestra el código que envía Cognito.
 */
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern SHAPE = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public EmailAddress {
        value = Require.text(value, "email").toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("El correo no tiene un formato válido");
        }
    }
}
