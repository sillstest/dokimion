package com.testquack.api.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Salted PBKDF2-HMAC-SHA256 hash for {@code auth.admin.password}, so the config holds a one-way
 * hash instead of a reversible secret.
 *
 * <p>Format: {@code pbkdf2-sha256:<iterations>:<base64 salt>:<base64 hash>}. Uses ':' rather than
 * '$' as the separator so the value survives shell, envsubst and YAML quoting unchanged.
 *
 * <p>Deliberately depends on nothing but the JDK, so the same source file doubles as the
 * hash generator (Java single-file launch, JDK 11+):
 * <pre>
 *   java api/src/main/java/com/testquack/api/security/AdminPasswordHash.java 'YourAdminPassword'
 * </pre>
 */
public final class AdminPasswordHash {

    public static final String PREFIX = "pbkdf2-sha256:";
    static final int DEFAULT_ITERATIONS = 600_000;   // OWASP 2023 guidance for PBKDF2-HMAC-SHA256
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private AdminPasswordHash() {
    }

    /** True if {@code configured} is in this class's hash format (vs. the legacy AES ciphertext). */
    public static boolean isHash(String configured) {
        return configured != null && configured.startsWith(PREFIX);
    }

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIX + DEFAULT_ITERATIONS + ":" + b64.encodeToString(salt) + ":"
                + b64.encodeToString(pbkdf2(password, salt, DEFAULT_ITERATIONS));
    }

    /** Constant-time check of {@code password} against a stored hash. False on any malformed input. */
    public static boolean matches(String password, String stored) {
        if (password == null || !isHash(stored)) {
            return false;
        }
        String[] parts = stored.substring(PREFIX.length()).split(":");
        if (parts.length != 3) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expected = Base64.getDecoder().decode(parts[2]);
            if (iterations < 1 || salt.length == 0 || expected.length == 0) {
                return false;
            }
            return MessageDigest.isEqual(expected, pbkdf2(password, salt, iterations));
        } catch (IllegalArgumentException e) {   // bad number or bad Base64
            return false;
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static void main(String[] args) {
        if (args.length != 1 || args[0].isEmpty()) {
            System.err.println("usage: java AdminPasswordHash.java '<admin password>'");
            System.exit(2);
        }
        System.out.println(hash(args[0]));
    }
}
