package com.redsaludandina.tools.cognito;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Genera contraseñas aleatorias que cumplen la política del pool: al menos una mayúscula, una minúscula, un
 * número y un símbolo. Los símbolos se limitan a los que Cognito acepta y que no hay que escapar en JSON ni
 * en la shell.
 */
final class DemoPasswords {

    static final int LENGTH = 24;

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!#%*+-=?_";
    private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;

    private final RandomGenerator random;

    DemoPasswords() {
        this(new SecureRandom());
    }

    DemoPasswords(RandomGenerator random) {
        this.random = random;
    }

    String next() {
        List<Character> characters = new ArrayList<>(LENGTH);
        for (String required : List.of(UPPER, LOWER, DIGITS, SYMBOLS)) {
            characters.add(pick(required));
        }
        while (characters.size() < LENGTH) {
            characters.add(pick(ALL));
        }
        Collections.shuffle(characters, Random.from(random));
        StringBuilder password = new StringBuilder(LENGTH);
        characters.forEach(password::append);
        return password.toString();
    }

    private char pick(String alphabet) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }
}
