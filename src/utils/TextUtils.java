package utils;

import crypto.Decryptor;
import crypto.Encryptor;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.nio.charset.CharacterCodingException;
import java.util.Base64;

public class TextUtils {
    public static String encryptText(String text, char[] password)
            throws GeneralSecurityException {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = Encryptor.encrypt(data, password);
        return Base64.getEncoder().encodeToString(encrypted);
    }

    public static String decryptText(String text, char[] password)
            throws GeneralSecurityException, CharacterCodingException {
        byte[] encrypted = Base64.getDecoder().decode(text.replaceAll("\\s", ""));
        byte[] data = Decryptor.decrypt(encrypted, password);
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
    }
}
