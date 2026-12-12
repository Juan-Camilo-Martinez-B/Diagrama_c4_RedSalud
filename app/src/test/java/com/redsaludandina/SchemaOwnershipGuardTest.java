package com.redsaludandina;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

class SchemaOwnershipGuardTest {

    @ParameterizedTest
    @ValueSource(strings = {"update", "create", "create-drop", "UPDATE"})
    void hibernateMayNotChangeTheSchema(String value) {
        SchemaOwnershipGuard guard = new SchemaOwnershipGuard();
        guard.setEnvironment(new MockEnvironment().withProperty(SchemaOwnershipGuard.DDL_AUTO, value));

        assertThatThrownBy(guard::verify).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Flyway");
    }

    @ParameterizedTest
    @ValueSource(strings = {"none", "validate"})
    void readOnlyModesAreAllowed(String value) {
        SchemaOwnershipGuard guard = new SchemaOwnershipGuard();
        guard.setEnvironment(new MockEnvironment().withProperty(SchemaOwnershipGuard.HBM2DDL_AUTO, value));

        assertThatCode(guard::verify).doesNotThrowAnyException();
    }
}
