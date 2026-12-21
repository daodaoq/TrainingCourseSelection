package cn.xuetu.auth.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordCodec {
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordCodec() {}

    public static String newSalt() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static String encode(String password, String salt) {
        return HexFormat.of().formatHex(hash(password, salt));
    }

    public static boolean matches(String password, String salt, String encoded) {
        return MessageDigest.isEqual(hash(password, salt), HexFormat.of().parseHex(encoded));
    }

    private static byte[] hash(String password, String salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(
                            new PBEKeySpec(
                                    password.toCharArray(),
                                    salt.getBytes(StandardCharsets.UTF_8),
                                    120000,
                                    256))
                    .getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Password hashing failed", exception);
        }
    }
}
