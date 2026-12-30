package crypto;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class KeyGenerator {
    // These settings are fixed for version 1 of our file format.
    private static final int ITERATIONS = 600_000;
    private static final int KEY_BITS = 256;

    public static SecretKey generateKey(char[] password, byte[] salt)
            throws GeneralSecurityException {
        if (password.length == 0) {
            throw new IllegalArgumentException("Enter a password.");
        }
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] key = factory.generateSecret(spec).getEncoded();
            try {
                return new SecretKeySpec(key, "AES");
            } finally {
                Arrays.fill(key, (byte) 0);
            }
        } finally {
            spec.clearPassword();
        }
    }
}
