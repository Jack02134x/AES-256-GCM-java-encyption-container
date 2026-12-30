package tests;

import crypto.CryptFormat;
import crypto.Decryptor;
import crypto.Encryptor;
import utils.FileUtils;
import utils.TextUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.FileAlreadyExistsException;
import java.util.Arrays;
import java.util.Random;
import javax.crypto.AEADBadTagException;

// A small standalone test program. No JUnit or external libraries needed.
public class CryptoTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        char[] password = "college-demo-password".toCharArray();
        char[] wrong = "wrong-password".toCharArray();
        String text = "Hello, Java!\nUnicode: \u0928\u092e\u0938\u094d\u0924\u0947 \uD83D\uDD12";
        String encoded = TextUtils.encryptText(text, password);
        check(text.equals(TextUtils.decryptText(encoded, password)), "Unicode text round trip");
        check(!encoded.equals(TextUtils.encryptText(text, password)), "Fresh random encryption");
        check("".equals(TextUtils.decryptText(TextUtils.encryptText("", password), password)),
                "Empty text round trip");
        byte[] binary = new byte[1024 * 1024];
        new Random(42).nextBytes(binary); // Test data only; not used for cryptography.
        byte[] encrypted = Encryptor.encrypt(binary, password);
        check(encrypted.length == binary.length + CryptFormat.OVERHEAD, "File format size");
        check(Arrays.equals(binary, Decryptor.decrypt(encrypted, password)), "Binary round trip");
        expect(AEADBadTagException.class, () -> Decryptor.decrypt(encrypted, wrong), "Wrong password rejected");
        byte[] modified = encrypted.clone();
        modified[modified.length - 1] ^= 1;
        expect(AEADBadTagException.class, () -> Decryptor.decrypt(modified, password), "Modified tag rejected");
        byte[] changedHeader = encrypted.clone();
        changedHeader[6] ^= 1;
        expect(AEADBadTagException.class, () -> Decryptor.decrypt(changedHeader, password), "Modified salt rejected");
        byte[] badMagic = encrypted.clone();
        badMagic[0] = 0;
        expect(IllegalArgumentException.class, () -> Decryptor.decrypt(badMagic, password), "Invalid header rejected");
        expect(IllegalArgumentException.class, () -> Decryptor.decrypt(new byte[10], password), "Truncated header rejected");
        expect(IllegalArgumentException.class, () -> TextUtils.decryptText("!invalid!", password), "Invalid Base64 rejected");
        expect(IllegalArgumentException.class, () -> Encryptor.encrypt(binary, new char[0]), "Empty password rejected");

        Path dir = Files.createTempDirectory("crypt-test-");
        Path original = dir.resolve("original.bin");
        Path locked = dir.resolve("original.bin.crypt");
        Path recovered = dir.resolve("recovered.bin");
        Path failed = dir.resolve("failed.bin");
        try {
            Files.write(original, binary);
            FileUtils.processFile(original, locked, password, true);
            FileUtils.processFile(locked, recovered, password, false);
            check(Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(recovered)), "File round trip");
            check(Arrays.equals(binary, Files.readAllBytes(original)), "Original preserved");
            expect(AEADBadTagException.class, () -> FileUtils.processFile(locked, failed, wrong, false), "Wrong file password rejected");
            check(!Files.exists(failed), "No output on failed decryption");
            expect(FileAlreadyExistsException.class, () -> FileUtils.processFile(locked, original, password, false), "Overwrite rejected");
            check(Arrays.equals(binary, Files.readAllBytes(original)), "Existing file unchanged");
            Files.write(original, new byte[0]);
            Files.delete(locked);
            Files.delete(recovered);
            FileUtils.processFile(original, locked, password, true);
            FileUtils.processFile(locked, recovered, password, false);
            check(Files.size(recovered) == 0, "Empty file round trip");
        } finally {
            Files.deleteIfExists(failed);
            Files.deleteIfExists(recovered);
            Files.deleteIfExists(locked);
            Files.deleteIfExists(original);
            Files.deleteIfExists(dir);
            Arrays.fill(password, '\0');
            Arrays.fill(wrong, '\0');
        }
        System.out.println("All " + passed + " tests passed.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++;
        System.out.println("PASS: " + name);
    }

    private interface TestAction {
        void run() throws Exception;
    }

    private static void expect(Class<? extends Exception> type, TestAction action, String name)
            throws Exception {
        try {
            action.run();
        } catch (Exception e) {
            if (!type.isInstance(e)) throw e;
            check(true, name);
            return;
        }
        throw new AssertionError(name + ": expected " + type.getSimpleName());
    }
}
