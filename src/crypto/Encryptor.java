package crypto;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class Encryptor {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static byte[] encrypt(byte[] data, char[] password)
            throws GeneralSecurityException {
        byte[] salt = new byte[CryptFormat.SALT_BYTES];
        byte[] iv = new byte[CryptFormat.IV_BYTES];
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(iv);

        SecretKey key = KeyGenerator.generateKey(password, salt);
        byte[] header = CryptFormat.createHeader(salt, iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key,
                new GCMParameterSpec(CryptFormat.TAG_BYTES * 8, iv));
        // Authenticate the unencrypted header too.
        cipher.updateAAD(header);
        byte[] encrypted = cipher.doFinal(data);

        byte[] result = Arrays.copyOf(header, header.length + encrypted.length);
        System.arraycopy(encrypted, 0, result, header.length, encrypted.length);
        return result;
    }
}
