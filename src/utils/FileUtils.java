package utils;

import crypto.CryptFormat;
import crypto.Decryptor;
import crypto.Encryptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

public class FileUtils {
    public static final int MAX_FILE_BYTES = 64 * 1024 * 1024;

    public static void processFile(Path input, Path output, char[] password,
            boolean encrypt) throws IOException, GeneralSecurityException {
        int limit = MAX_FILE_BYTES + (encrypt ? 0 : CryptFormat.OVERHEAD);
        if (Files.size(input) > limit) {
            throw new IOException("File exceeds the 64 MiB plaintext limit.");
        }
        byte[] data;
        try (InputStream stream = Files.newInputStream(input)) {
            // Also enforce the limit if the file grows while we read it.
            data = stream.readNBytes(limit + 1);
        }
        if (data.length > limit) {
            throw new IOException("File exceeds the 64 MiB plaintext limit.");
        }
        byte[] result = encrypt ? Encryptor.encrypt(data, password)
                                : Decryptor.decrypt(data, password);
        saveNewFile(output, result);
    }

    public static void saveNewFile(Path output, byte[] data) throws IOException {
        // Only publish the result after a successful write. Never overwrite a file.
        Path target = output.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), ".crypt-", ".tmp");
        try {
            Files.write(temporary, data);
            Files.move(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
