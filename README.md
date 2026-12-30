# Crypt — Java Encryption & Decryption

A small college Java project that encrypts and decrypts text and files using AES-256-GCM. It uses a custom `.crypt` container format and a password-derived key. The interface is built with Java Swing and a small custom-painted theme, and there are no external libraries, build tools or internet requirements.

This document explains how to run the project, every source file, its important methods, and the Java libraries used. Read [WORKING.md](WORKING.md) for the detailed encryption/decryption process and binary format.

## 1. Requirements and running the project

- Java 17 or newer (a JDK is needed to compile; a compatible graphical Java runtime can run the JAR).
- Windows, Linux or macOS with a graphical desktop/session.
- No Maven, Gradle, database or network connection.

Open a terminal in the extracted `Crypt` directory. Check your Java version:

```sh
java -version
```

### Run the included executable JAR

```sh
java -jar Crypt.jar
```

You can also double-click the JAR if your operating system associates JAR files with Java. On Linux, use the terminal command if double-clicking does not work. The JAR is a compiled application, not an installer.

### Compile the source yourself

The following commands work from the project directory on Windows Command Prompt, PowerShell, and Linux/macOS terminals (including fish):

```sh
javac --release 17 -d out @sources.txt
java -cp out main.Main
```

`javac` is the compiler. `--release 17` produces code and uses APIs compatible with Java 17. `-d out` places compiled classes in `out`, and `@sources.txt` tells the compiler to read its input filenames from that text file. `java -cp out main.Main` launches the main class using `out` as the classpath.

To rebuild the executable JAR after editing:

```sh
jar --create --file Crypt.jar --main-class main.Main -C out .
java -jar Crypt.jar
```

The JAR manifest records `main.Main` as the entry point. It contains compiled application classes, not the tests or documentation.

### Run the tests

After compiling the application, use:

```sh
javac --release 17 -cp out -d out tests/CryptoTest.java
java -cp out tests.CryptoTest
```

The tests use a normal Java `main` method instead of an external testing framework. They print `PASS` for each successful check and throw an exception on failure. The supplied suite contains 19 checks. A separate GUI smoke test was also run during packaging (not included in the source tree).

## 2. Using the application

The window has **Encryption** and **Decryption** switches at the top, and each has **Text** and **File** mode switches.

| Task | Steps |
|---|---|
| Encrypt text | Encryption → Text → enter text and password → Encrypt → copy or save the Base64 result. |
| Decrypt text | Decryption → Text → paste the Base64 result and enter the same password → Decrypt. |
| Encrypt a file | Encryption → File → Browse → select any file → enter password → Encrypt → choose a new output filename. |
| Decrypt a file | Decryption → File → Browse → select encrypted file → enter original password → Decrypt → choose a new output filename. |

The password field is cleared when an operation starts. It must be entered again on the other tab. Passwords are case-sensitive and spaces are significant. Use a long, unique password for actual sensitive data, not a classroom example.

File encryption suggests adding `.crypt` to the full filename. Decryption suggests removing that suffix; if the original still exists, choose a different filename or directory. The program never intentionally overwrites an existing output. The input is left unchanged. In text mode, Save output writes ordinary UTF-8 text (Base64 on the encryption tab, plaintext on the decryption tab). Copy output uses the operating system clipboard.

## 3. Project structure

```text
Crypt/
├── src/
│   ├── main/
│   │   └── Main.java
│   ├── ui/
│   │   ├── MainWindow.java
│   │   ├── OperationPanel.java
│   │   └── Theme.java
│   ├── crypto/
│   │   ├── KeyGenerator.java
│   │   ├── CryptFormat.java
│   │   ├── Encryptor.java
│   │   └── Decryptor.java
│   └── utils/
│       ├── TextUtils.java
│       └── FileUtils.java
├── tests/
│   └── CryptoTest.java
├── sources.txt
├── Crypt.jar
├── README.md
└── WORKING.md
```

There are four application packages and ten Java application files, plus a separate test package. A Java package groups related classes; the directory structure mirrors the `package` declaration. `import` statements let a class refer to another package's public classes by their simple names.

| Package | Responsibility |
|---|---|
| `main` | Entry point only. |
| `ui` | Swing windows, controls, user interaction, and error messages. |
| `crypto` | Key derivation, encryption, decryption, and encrypted data format. No GUI dependencies. |
| `utils` | Conversion between user-facing text/files and the byte arrays accepted by the crypto package. |
| `tests` | Standalone automated checks (not part of the application JAR). |

The dependencies flow in one direction:

```text
main.Main
    ↓
ui.MainWindow → ui.OperationPanel
    ↓
utils.TextUtils / utils.FileUtils
    ↓
crypto.Encryptor / crypto.Decryptor
    ↓
crypto.KeyGenerator / crypto.CryptFormat
```

## 4. Explanation of every Java file

### `src/main/Main.java`

**Purpose:** Start the application.

`public static void main(String[] args)` is the method Java executes first. `static` means we do not need a `Main` object. `args` holds optional command-line arguments (unused here).

```java
SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
```

`SwingUtilities.invokeLater` schedules the lambda on Swing's Event Dispatch Thread (EDT). Swing components must be created and updated on this thread. `new MainWindow()` constructs the GUI and `setVisible(true)` displays it. This file deliberately contains no encryption or UI layout code.

### `src/ui/MainWindow.java`

**Purpose:** Create the top-level application window, the branded header, and the two operation views.

`MainWindow extends JFrame`, so it inherits the normal features of a desktop window. Its constructor calls `super(...)` to set the title, applies the Nimbus look and feel when available (falling back to the system theme), and sets the content built by `buildContent()`.

The header is a gradient panel containing the application name, a short description and a small algorithm badge. Below it, two custom-painted toggle buttons act as the **Encryption** and **Decryption** switches. A `ButtonGroup` keeps exactly one selected. Each switch shows one of two independent `OperationPanel` instances:

```java
CardLayout operationCards = new CardLayout();
JPanel operations = new JPanel(operationCards);
operations.add(new OperationPanel(true), "encryption");
operations.add(new OperationPanel(false), "decryption");

encryptionTab.addItemListener(e -> {
    if (e.getStateChange() == ItemEvent.SELECTED) {
        operationCards.show(operations, "encryption");
    }
});
```

Both panels are instances of the same class, with a different boolean flag. This avoids writing two almost identical panels and preserves separate input and state for each tab. `buildContent()` is kept separate from the `JFrame` so the layout can be rendered off-screen for visual checks. The constructor configures close behaviour, sets the window size and minimum size, and centers the window on screen.

### `src/ui/Theme.java`

**Purpose:** Keep the visual style in one place and provide a few small custom-painted Swing controls.

`Theme` is a package-private helper class (not an application feature). It stores the palette (background, surface, border, accent, muted, danger and success colours), picks a suitable installed sans-serif and monospace font family, and provides factory methods for labels, cards and tinted panels.

The nested classes are small `JComponent` subclasses that override `paintComponent`:

| Nested class | Role |
|---|---|
| `RoundedPanel` | Draws a rounded filled (and optionally outlined) background. |
| `GradientPanel` | Draws the indigo-to-violet header gradient. |
| `Button` | Draws a filled primary button or bordered secondary button, with hover, focus and disabled states. |
| `Toggle` | Draws the pill-shaped Encryption/Decryption and Text/File switches. |
| `Field` / `PasswordField` | Draw rounded single-line input fields with a focus accent. |
| `TextBox` | Wraps a `JTextArea` in a scroll pane inside a rounded border, without opaque square corners. |

All custom drawing uses `Graphics2D` with antialiasing and standard `java.awt` classes. No image assets or external libraries are needed. Keeping these details here means the rest of the UI code only describes layout and behaviour.

### `src/ui/OperationPanel.java`

**Purpose:** Implement the actual controls and respond to user actions. It is the largest source file because Swing layouts and events require more code than the cryptography calls.

`OperationPanel extends JPanel`. It stores an `encrypt` boolean (`true` for encryption), input/output text areas, a masked password field, Text/File mode switches, file picker controls, and a status label. Each tab has its own independent panel and state. Labels, cards and controls are built with the helpers in `Theme`.

| Method or section | What the code does |
|---|---|
| Constructor | Creates the mode selector, password row, action button and status label. Registers action listeners. |
| `createTextPanel()` | Creates scrollable input and read-only output text areas. Adds Copy and Save output buttons. |
| `createFilePanel()` | Displays the chosen input path, Browse button and a short explanation of the file size limit. |
| `createControls()` | Builds the password row, the primary action button and the status label in a rounded card. |
| `setStatus(...)` | Updates the status text and its colour (accent while busy, green on success, red on failure). |
| `saveText()` | Opens a save dialog, converts output to UTF-8, and uses the same non-overwriting save helper as file mode. |
| `chooseInput()` | Opens `JFileChooser` and stores the selected file as a `Path`. |
| `chooseOutput()` | Suggests an output name, opens a save dialog, and returns the chosen path, or `null` on cancellation. |
| `runOperation()` | Reads the mode and password, validates the selection, captures the input and starts a background operation. |
| `doInBackground()` | The `SwingWorker` method that calls `TextUtils` or `FileUtils`; clears its password array in `finally`. |
| `done()` | Runs on the EDT after the worker completes. Retrieves the result using `get()` and displays it or shows an error. |
| `setBusy()` | Disables conflicting controls during processing, then enables them when processing finishes. |
| `showError()` | Updates the status label and opens an error dialog. |

The important decision in the worker is a simple conditional:

```java
return encrypt ? TextUtils.encryptText(text, secret)
               : TextUtils.decryptText(text, secret);
```

The `? :` operator is shorthand for an `if/else` that chooses a value. File mode instead calls `FileUtils.processFile` using the same flag.

`ButtonGroup` ensures only one mode switch can be selected; `CardLayout` switches between text and file panels. `BorderLayout`, `GridLayout`, `BoxLayout`, and `FlowLayout` arrange controls. When a switch changes, an `ItemListener` checks that it became selected before showing the matching card. `SwingWorker` keeps password derivation and file I/O off the UI thread, so the application remains responsive. The `done()` method handles exceptions wrapped in `ExecutionException`, including wrong-password/tamper errors and existing-output errors.

### `src/crypto/KeyGenerator.java`

**Purpose:** Generate the same AES key whenever the same password and salt are provided.

`ITERATIONS = 600_000` and `KEY_BITS = 256` are fixed constants for format version 1. `static final` means they belong to the class and cannot be reassigned.

`generateKey(char[] password, byte[] salt)` rejects an empty password, creates a `PBEKeySpec` containing the password, salt, iteration count and requested key length, and asks `SecretKeyFactory` to run `PBKDF2WithHmacSHA256`.

```java
PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
byte[] key = factory.generateSecret(spec).getEncoded();
return new SecretKeySpec(key, "AES");
```

The actual method wraps this logic in `try/finally` blocks. The temporary key byte array is zeroed after `SecretKeySpec` copies it, and `spec.clearPassword()` clears the password copy in the specification. This reduces unnecessary retention, but Java does not guarantee complete secure memory erasure.

### `src/crypto/CryptFormat.java`

**Purpose:** Define the custom encrypted container and keep both cryptographic classes in agreement.

The constants specify the `CRYPT` magic bytes, version 1, 16-byte salt, 12-byte IV and 16-byte authentication tag. Offsets and the header size are calculated from those constants rather than repeated as unrelated numbers.

| Method | Purpose |
|---|---|
| `createHeader(salt, iv)` | Uses a `ByteBuffer` to concatenate magic, version, salt and IV into 34 bytes. |
| `validate(data)` | Checks the minimum length (50 bytes), identifier and supported version before the decryptor reads fields. |
| `readSalt(data)` | Copies bytes at offsets 6–21 into a new salt array. |
| `readIV(data)` | Copies bytes at offsets 22–33 into a new IV array. |

The last two methods expect validated input. `Arrays.copyOfRange` uses an exclusive end index. The format does not contain a filename, password, or encryption key. The encrypted payload follows the header.

### `src/crypto/Encryptor.java`

**Purpose:** Convert arbitrary plaintext bytes into our authenticated encrypted container.

The public static method `encrypt(byte[] data, char[] password)`:

1. Creates salt and IV arrays and fills them using `SecureRandom.nextBytes`.
2. Calls `KeyGenerator.generateKey` and `CryptFormat.createHeader`.
3. Gets `Cipher.getInstance("AES/GCM/NoPadding")` and initializes it in `ENCRYPT_MODE` using the AES key and `GCMParameterSpec` (128-bit authentication tag and 12-byte IV).
4. Calls `cipher.updateAAD(header)` so that the visible header is authenticated too.
5. Calls `cipher.doFinal(data)` to produce ciphertext followed by the authentication tag.
6. Uses `Arrays.copyOf` and `System.arraycopy` to join the header and encrypted output, and returns the result.

This class contains no GUI or filesystem code. `SecureRandom` is a cryptographic random-number generator, unlike `java.util.Random`.

### `src/crypto/Decryptor.java`

**Purpose:** Validate and reverse the encrypted container format.

The public static method `decrypt(byte[] data, char[] password)` validates the header, retrieves its salt and IV, and derives the original key from the entered password. It initializes the AES-GCM cipher with `DECRYPT_MODE`, supplies the original header as AAD, and calls:

```java
return cipher.doFinal(data, CryptFormat.HEADER_BYTES,
        data.length - CryptFormat.HEADER_BYTES);
```

This tells the cipher to process only the payload and tag, starting after the header. GCM checks the authentication tag before returning plaintext. An incorrect password or modified authenticated data causes `AEADBadTagException`. Invalid identifiers or versions are rejected earlier by `CryptFormat`.

### `src/utils/TextUtils.java`

**Purpose:** Adapt Java strings to and from the binary encryption interface.

`encryptText(String text, char[] password)` uses `String.getBytes(StandardCharsets.UTF_8)` to obtain bytes, calls the encryptor, and uses `Base64.getEncoder().encodeToString` to return printable text.

`decryptText(String text, char[] password)` removes ordinary whitespace from the pasted Base64 string, decodes it using `Base64.getDecoder().decode`, calls the decryptor, and uses a UTF-8 decoder to reconstruct the original string. Invalid Base64 or invalid UTF-8 is rejected instead of silently producing incorrect characters.

UTF-8 and Base64 are encoding methods, not encryption algorithms. The password is used by the crypto package, not by either encoding method.

### `src/utils/FileUtils.java`

**Purpose:** Read arbitrary file bytes, call the crypto package, and save a new output file.

`MAX_FILE_BYTES` is 64 × 1024 × 1024 bytes (64 MiB). This is a deliberate limit to keep the simple in-memory implementation manageable. Decryption accepts up to 50 additional bytes for the container header and tag.

`processFile(Path input, Path output, char[] password, boolean encrypt)` checks the input size with `Files.size`, opens an `InputStream`, and reads at most the limit plus one byte using `readNBytes`. Checking the actual number of bytes read prevents silently accepting an oversized file if its length changes after the initial size check. A try-with-resources block closes the stream automatically.

The method then calls `Encryptor.encrypt` or `Decryptor.decrypt`, depending on the boolean, and passes the result to `saveNewFile`.

`saveNewFile(Path output, byte[] data)` writes to a temporary file in the destination directory and moves it to the requested filename with `Files.move` without `REPLACE_EXISTING`. This refuses existing destination files. A `finally` block attempts to delete the temporary file. Decryption errors occur before the saving method is called. This is not an atomic/durable filesystem transaction; forced termination or storage failures can leave temporary files.

The data is never interpreted as an image, video or document; the original bytes are all that matters.

### `tests/CryptoTest.java`

**Purpose:** Verify the core logic without a GUI or testing framework.

`main` creates test passwords, Unicode text, a deterministic 1 MiB binary array, and temporary files. It checks successful round trips, different encrypted outputs, invalid input, wrong passwords, modified data, non-overwriting behaviour and empty data. `new Random(42)` is used solely to generate reproducible test data; the real encryptor uses `SecureRandom`.

`check(boolean condition, String name)` throws `AssertionError` on failure and prints/counts successful checks. `expect(...)` runs a lambda and ensures it throws the expected exception class. The private `TestAction` interface allows test lambdas that throw checked exceptions. Temporary files and password arrays are cleaned in a `finally` block.

## 5. Other project files

| File | Purpose |
|---|---|
| `sources.txt` | Relative paths of all ten application `.java` files, one per line, for `javac @sources.txt`. |
| `Crypt.jar` | Ready-to-run application, compiled from the included source with Java 17 compatibility. |
| `README.md` | Setup, code walkthrough and standard-library reference (this document). |
| `WORKING.md` | Detailed technical explanation of password derivation, AES-GCM, binary layout, text/file workflows and limitations. |

## 6. Java standard libraries used

All are part of Java; none needs to be downloaded separately. The main Java modules used are `java.base` (core APIs) and `java.desktop` (Swing/AWT).

| Library or class | Role in Crypt |
|---|---|
| `javax.swing` | `JFrame`, `JPanel`, `JLabel`, `JTextArea`, `JTextField`, `JPasswordField`, `JButton`, `JToggleButton`, `ButtonGroup`, `JScrollPane`, `JFileChooser`, `JOptionPane`, `BorderFactory`, `Box`, `BoxLayout`, `UIManager`, `SwingUtilities`, `SwingWorker`: desktop GUI, layout and event handling. |
| `java.awt` | `Color`, `Font`, `Dimension`, `Component`, `Cursor`, `BorderLayout`, `CardLayout`, `FlowLayout`, `GridLayout`, `GradientPaint`, `BasicStroke`, `Graphics`, `Graphics2D`, `RenderingHints`, `Toolkit`: colours, fonts, layout, custom painting and clipboard access. |
| `javax.swing.plaf.basic` | `BasicButtonUI`, `BasicToggleButtonUI`: consistent custom-painted buttons and switches. |
| `java.awt.event` | `ItemEvent`, `ItemListener`, `MouseAdapter`, `MouseEvent`, `FocusAdapter`, `FocusEvent`: mode-switch changes and hover/focus feedback. |
| `java.awt.datatransfer.StringSelection` | Wraps text for copying to the clipboard. |
| `javax.crypto.Cipher` | AES-GCM encryption and authenticated decryption. |
| `javax.crypto.SecretKey`, `SecretKeyFactory` | Represent keys and derive them using PBKDF2. |
| `javax.crypto.AEADBadTagException` | Indicates failed GCM authentication. |
| `javax.crypto.spec.PBEKeySpec` | Password, salt, iteration count and desired key size. |
| `javax.crypto.spec.SecretKeySpec` | Wraps raw derived bytes as an AES key. |
| `javax.crypto.spec.GCMParameterSpec` | Specifies tag length in bits and the IV. |
| `java.security.SecureRandom` | Generates cryptographically suitable random salts and IVs. |
| `java.security.GeneralSecurityException` | Common checked exception for cryptographic failures. |
| `java.nio.ByteBuffer` | Builds a binary header and wraps bytes for UTF-8 decoding. |
| `java.nio.charset.StandardCharsets`, `CharacterCodingException` | UTF-8 conversion and decoding errors. |
| `java.nio.file.Files`, `Path`, `FileAlreadyExistsException` | Filesystem paths, size checking, reading, writing, moving and error handling. |
| `java.io.InputStream`, `IOException`, `File` | Byte input, I/O errors and Swing-compatible filenames. |
| `java.util.Arrays` | Array copying, comparison and clearing sensitive temporary arrays. |
| `java.util.Base64` | Printable representation of encrypted binary data. |
| `java.util.concurrent.ExecutionException` | Reports errors from a SwingWorker's background task. |
| `java.util.Random` | Reproducible random test bytes only. |
| `java.lang` (implicitly imported) | `String`, `System`, `Thread`, `Exception`, `IllegalArgumentException`, `AssertionError` and other fundamental types. |

## 7. Important Java concepts demonstrated

- Packages and imports organize code by responsibility.
- Classes and inheritance (`extends JFrame`, `extends JPanel`) build the GUI.
- Constructors initialize objects; fields store panel state.
- `static` utility methods can be called without creating helper objects.
- `private` limits implementation details; `public` exposes the methods other packages need.
- Arrays, strings and primitive types represent bytes, passwords and control state.
- Exceptions, `try/catch/finally`, and try-with-resources handle failure and cleanup.
- Lambda expressions register UI actions and test operations.
- An anonymous `SwingWorker` subclass overrides background/completion methods.
- Custom painting with `Graphics2D`, combined with `ButtonGroup` and `ItemListener`, gives the interface a consistent look without external libraries.

## 8. Limitations and possible improvements

This is an educational application using established cryptographic primitives, not an independently audited security product. The whole file is held in memory, with multiple temporary arrays; 64 MiB is the chosen plaintext limit, and actual memory requirements are higher. Large files may need streaming or a carefully designed authenticated chunked format. File names, timestamps, and permissions are not embedded; the suggested filename is based on the input filename, and only file contents are restored. Text mode is intended for ordinary amounts of text rather than huge pasted data.

There is no password recovery, no folder encryption, no file compression, no password strength meter, and no protection against malware or someone who already has access to the original data. Original files are retained, and saving plaintext or copying it to the clipboard exposes it to the usual operating-system mechanisms. Passwords and plaintext can still exist in process memory. See `WORKING.md` for the cryptographic limitations.
