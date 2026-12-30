package crypto;

import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class Decryptor {
    public static byte[] decrypt(byte[] data, char[] password)
            throws GeneralSecurityException {
        CryptFormat.validate(data);
        byte[] salt = CryptFormat.readSalt(data);
        byte[] iv = CryptFormat.readIV(data);
        SecretKey key = KeyGenerator.generateKey(password, salt);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key,
                new GCMParameterSpec(CryptFormat.TAG_BYTES * 8, iv));
        cipher.updateAAD(data, 0, CryptFormat.HEADER_BYTES);

        // doFinal verifies the authentication tag before returning plaintext.
        return cipher.doFinal(data, CryptFormat.HEADER_BYTES,
                data.length - CryptFormat.HEADER_BYTES);
    }
}
