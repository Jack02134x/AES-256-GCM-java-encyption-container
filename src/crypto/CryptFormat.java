package crypto;

import java.nio.ByteBuffer;
import java.util.Arrays;

// Defines the binary layout shared by the encryptor and decryptor.
public class CryptFormat {
    private static final byte[] MAGIC = {'C', 'R', 'Y', 'P', 'T'};
    private static final byte VERSION = 1;
    public static final int SALT_BYTES = 16;
    public static final int IV_BYTES = 12;
    public static final int TAG_BYTES = 16;
    private static final int SALT_OFFSET = MAGIC.length + 1;
    private static final int IV_OFFSET = SALT_OFFSET + SALT_BYTES;
    public static final int HEADER_BYTES = IV_OFFSET + IV_BYTES;
    public static final int OVERHEAD = HEADER_BYTES + TAG_BYTES;

    public static byte[] createHeader(byte[] salt, byte[] iv) {
        return ByteBuffer.allocate(HEADER_BYTES)
                .put(MAGIC).put(VERSION).put(salt).put(iv).array();
    }

    public static void validate(byte[] data) {
        if (data.length < OVERHEAD ||
                !Arrays.equals(MAGIC, Arrays.copyOf(data, MAGIC.length))) {
            throw new IllegalArgumentException("Not a valid CRYPT file or text.");
        }
        if (data[MAGIC.length] != VERSION) {
            throw new IllegalArgumentException("Unsupported CRYPT format version.");
        }
    }

    public static byte[] readSalt(byte[] data) {
        return Arrays.copyOfRange(data, SALT_OFFSET, IV_OFFSET);
    }

    public static byte[] readIV(byte[] data) {
        return Arrays.copyOfRange(data, IV_OFFSET, HEADER_BYTES);
    }
}
