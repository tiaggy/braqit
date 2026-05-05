package me.tiaggy.braqit.infrastructure.security;

import me.tiaggy.braqit.domain.port.PasswordHasher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public class Sha256PasswordHasher implements PasswordHasher {

    private static final SecureRandom RNG = new SecureRandom();

    @Override
    public Hashed hash(String plain) {
        byte[] saltBytes = new byte[16];
        RNG.nextBytes(saltBytes);
        String salt = Base64.getEncoder().encodeToString(saltBytes);
        return new Hashed(sha256(salt + ":" + plain), salt);
    }

    @Override
    public boolean verify(String plain, String expectedHash, String salt) {
        return sha256(salt + ":" + plain).equals(expectedHash);
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(out);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
