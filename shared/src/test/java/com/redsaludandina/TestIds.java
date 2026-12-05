package com.redsaludandina;

import com.redsaludandina.shared.domain.ClinicalId;

/**
 * ULID válidos y deterministas para las pruebas.
 *
 * Vive en el test-jar de shared para que todos los módulos lo reutilicen (dependencia {@code
 * shared:test-jar} en sus pom).
 */
public final class TestIds {

    private TestIds() {
    }

    public static ClinicalId id(int n) {
        return ClinicalId.of(String.format("01ARZ3NDEKTSV4RRFFQ69G%04d", n));
    }

    public static String ulid(int n) {
        return id(n).value();
    }
}
