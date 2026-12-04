package com.redsaludandina.shared.domain;

/**
 * Una regla de negocio impidió la operación. El {@link #code()} es estable para que los adaptadores
 * lo traduzcan (por ejemplo, la sincronización offline lo devuelve como «rechazado»).
 *
 * Ejemplos de códigos: CARE_WITHOUT_REASON y ATTACHMENT_CONFLICT (Episode), REQUIRES_SERVER (sync offline),
 * IDEMPOTENCY_KEY_REUSED (SyncReceipt), INCOMPLETE_ATTRIBUTES (User). {@code ErrorHandler} la responde como
 * HTTP 409 con la propiedad {@code code}; {@code FailureClassifier} la vuelve REJECTED en un lote offline.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = Require.text(code, "code");
    }

    public String code() {
        return code;
    }
}
