package com.redsaludandina.identity.internal.application;

import com.redsaludandina.shared.domain.BusinessRuleException;

/** El código del correo no coincide, venció o no corresponde a ningún registro pendiente. */
public class InvalidCodeException extends BusinessRuleException {

    public static final String INVALID_CODE = "INVALID_CODE";

    public InvalidCodeException() {
        super(INVALID_CODE, "El código no es válido o venció");
    }
}
