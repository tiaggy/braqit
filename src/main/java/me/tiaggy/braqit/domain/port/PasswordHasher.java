package me.tiaggy.braqit.domain.port;

public interface PasswordHasher {
    Hashed hash(String plain);
    boolean verify(String plain, String expectedHash, String salt);

    record Hashed(String hash, String salt) {}
}
