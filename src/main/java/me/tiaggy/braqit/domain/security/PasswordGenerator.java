package me.tiaggy.braqit.domain.security;

import java.security.SecureRandom;

public final class PasswordGenerator {

    private static final String ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ" +
            "abcdefghjkmnpqrstuvwxyz" +
            "23456789";
    private static final SecureRandom RNG = new SecureRandom();

    private PasswordGenerator() {}

    public static String generate() { return generate(10); }

    public static String generate(int length) {
        if (length < 4) length = 4;
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ALPHABET.charAt(RNG.nextInt(ALPHABET.length())));
        return sb.toString();
    }
}
