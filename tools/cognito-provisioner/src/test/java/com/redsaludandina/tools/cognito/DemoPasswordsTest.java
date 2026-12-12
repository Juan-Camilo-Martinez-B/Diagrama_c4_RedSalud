package com.redsaludandina.tools.cognito;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class DemoPasswordsTest {

    private final DemoPasswords passwords = new DemoPasswords();

    @RepeatedTest(50)
    void everyPasswordMeetsThePoolPolicy() {
        String password = passwords.next();

        assertThat(password).hasSize(DemoPasswords.LENGTH);
        assertThat(password).containsPattern("[A-Z]").containsPattern("[a-z]").containsPattern("[0-9]")
                .containsPattern("[!#%*+\\-=?_]");
        assertThat(password).doesNotContain("\"", "\\", "'", "$", " ");
    }

    @Test
    void passwordsAreNotRepeated() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            generated.add(passwords.next());
        }

        assertThat(generated).hasSize(1_000);
    }
}
