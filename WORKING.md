# Crypt — How the encryption and decryption work

This document describes the exact technical design implemented in the project. The code uses standard AES-256-GCM encryption with a custom, versioned binary container called CRYPT. We designed the container and application workflow, not the AES algorithm itself. For source files, Java libraries, and build instructions, see [README.md](README.md).

## 1. The basic idea: everything is bytes

Every file consists of bytes, regardless of whether it contains text, images, video, music, executable instructions or a PDF document. A byte has eight bits, which gives it 256 possible bit patterns. Java represents each byte using the `byte` type (signed values -128 through 127); this does not change the underlying bit pattern.

For example, the string `Hello` encoded in UTF-8 has five bytes:

| Character | Decimal value | Hexadecimal | Binary |
|---|---:|---|---|
| H | 72 | 48 | 01001000 |
| e | 101 | 65 | 01100101 |
| l | 108 | 6C | 01101100 |
| l | 108 | 6C | 01101100 |
| o | 111 | 6F | 01101111 |

In Java, these are stored in a `byte[]`. A PNG or MP4 file is also represented as a `byte[]`, although its bytes are generally not readable as text. The encryption algorithm does not need to know their meaning or the file extension. Its job is to transform the bytes into ciphertext and later recover precisely the original bytes.

The application uses one common encryption function and one common decryption function for both text and file mode:

```text
Text → UTF-8 bytes ──┐
                     ├── Encryptor → CRYPT bytes ──┬── Base64 text
File → raw bytes ────┘                             └── .crypt file

Base64 text → decode ─┐
                      ├── Decryptor → original bytes ──┬── UTF-8 text
.crypt file → read ───┘                                └── original file contents
```

Base64 is only a text representation of the binary CRYPT container. It is not a second encryption algorithm.

## 2. Cryptographic settings

The version 1 implementation uses the following fixed settings:

| Setting | Value |
|---|---|
| Symmetric cipher | AES-256 |
| Cipher mode | GCM (Galois/Counter Mode) |
| Java cipher transformation | `AES/GCM/NoPadding` |
| Password-based key derivation | `PBKDF2WithHmacSHA256` |
| PBKDF2 iteration count | 600,000 |
| Key length | 256 bits (32 bytes) |
| Salt length | 128 bits (16 bytes) |
| IV / nonce length | 96 bits (12 bytes) |
| GCM authentication tag length | 128 bits (16 bytes) |
| Randomness source | `java.security.SecureRandom` |
| Text encoding | UTF-8 |
| Encrypted text representation | Standard Base64 |
| Container identifier / version | ASCII `CRYPT`, byte `0x01` |

The JDK supplies the underlying cryptographic algorithms. We use them through the Java Cryptography Architecture (JCA) and Java Cryptography Extension (JCE) APIs, without implementing AES or HMAC ourselves.

## 3. Passwords, salts and keys

AES expects a key of a supported fixed size. A password typed by the user may have any length and may include Unicode characters, so the program must derive a suitable key from it. We do not use the password directly as an AES key, pad it with zeros, or save the password in the encrypted data.

### 3.1 What the salt does

At encryption time, `SecureRandom.nextBytes` fills a new 16-byte array. This random array is the salt. The salt is an input to the password-based key derivation function and is stored in the encrypted header. It need not be kept secret. Two encryptions with the same password will almost certainly receive different salts and therefore different keys.

A salt prevents precomputed password-to-key tables from being generally reusable across many encrypted files. It does not make a short or predictable password strong.

### 3.2 Deriving the key with PBKDF2

PBKDF2 means Password-Based Key Derivation Function 2. HMAC-SHA256 is its pseudorandom function in this project. Java receives four inputs:

```text
Password entered by the user (char[])
Random 16-byte salt (byte[])
600,000 iterations
256-bit requested key length
                  ↓
           PBKDF2-HMAC-SHA256
                  ↓
            32-byte AES key
```

PBKDF2 is deterministic: the same password, salt, pseudorandom function, iteration count and output length produce the same key. Different inputs normally produce different keys. The 600,000 iterations deliberately increase the computational cost of trying a password, including an attacker's offline guesses.

More precisely, PBKDF2 derives blocks of output. Because the requested output here is 32 bytes and HMAC-SHA256 outputs 32 bytes, only one block is needed. In mathematical notation:

```text
U1 = HMAC-SHA256(P, S || INT32_BE(1))
Uj = HMAC-SHA256(P, U(j-1))     for j = 2 through 600000
T1 = U1 XOR U2 XOR ... XOR U600000
DK = T1                         (32 bytes)
```

`P` is the password as handled by Java's PBKDF2 provider, `S` is the salt, `||` means concatenate, `INT32_BE(1)` is the four-byte big-endian block index, and `DK` is the derived key. HMAC is a keyed hash construction; the XOR operation combines all the intermediate blocks. Our program does not manually implement this loop; `SecretKeyFactory.generateSecret` performs it using the configured provider. Java-to-Java decryption uses the same algorithm and password representation; a separate non-Java implementation must reproduce the provider's password-to-byte conversion, particularly for non-ASCII passwords.

### 3.3 What AES does with the key

AES is a symmetric block cipher, so the same secret key is used for encryption and decryption. AES operates on 128-bit blocks and, with a 256-bit key, uses 14 rounds. These rounds combine substitution, shifting, mixing and round-key addition (with the final round omitting MixColumns). The JDK handles these details.

We use AES in GCM mode instead of encrypting independent blocks. GCM combines counter-mode encryption with an authentication calculation. Counter mode generates a keystream from AES and counters associated with the IV; it XORs that keystream with the plaintext. Decryption uses the corresponding keystream to reverse the XOR. GCM additionally authenticates the ciphertext and supplied associated data. A single incorrect bit in protected data should cause authentication to fail, except with a negligible forgery probability under the algorithm's security assumptions.

The IV (initialization vector, also called a nonce here) is a separate random 12-byte value. It does not need to be secret, but it must not be reused with the same AES key. A fresh salt and IV are generated on every encryption. Random generation makes accidental reuse extremely unlikely for this application's intended scale. The 16-byte GCM tag is returned by Java at the end of the ciphertext. `NoPadding` is appropriate because GCM can process plaintext that is not a multiple of the AES block size.

### 3.4 Where is the password/key stored?

Neither the user password nor the AES key is written into the container. The derived key is used temporarily in memory. The code clears some mutable password and key arrays as soon as possible, but Java does not guarantee that every copy is erased immediately.

The salt, IV and authentication tag are stored, because the decryption side needs them. These values are not sufficient to decrypt the ciphertext without the key (or the correct password to derive it). Anyone with the encrypted data can still attempt offline password guesses. Password strength matters.

## 4. Our custom CRYPT binary format

We define our own file format around AES-GCM. A file named `example.png.crypt` contains exactly the following fields in this order. Offsets are zero-based and inclusive in the table.

| Offset | Length | Field | Meaning |
|---|---:|---|---|
| 0–4 | 5 bytes | Magic | ASCII `CRYPT` (`43 52 59 50 54` in hexadecimal) |
| 5 | 1 byte | Version | `01` in hexadecimal for version 1 |
| 6–21 | 16 bytes | Salt | Random PBKDF2 input |
| 22–33 | 12 bytes | IV | Random GCM nonce |
| 34 onward | N bytes | Ciphertext | Encrypted original contents, N = plaintext length in bytes |
| 34 + N through 49 + N | 16 bytes | Tag | GCM authentication tag |

```text
| CRYPT | 01 |     Salt     |      IV     | Ciphertext |  Tag  |
|  5 B  | 1 B|     16 B     |     12 B    |    N B     | 16 B  |
|------------- 34-byte header ------------|------ payload -----|
```

The total binary size is always `N + 50` bytes. The smallest valid container (encrypting zero bytes) is 50 bytes. There is no padding, stored length field, filename field, or compression. The ciphertext length is inferred from the entire container length minus 50. The `.crypt` extension is a convention, not a security feature; validation uses the actual header bytes.

The first 34 bytes are also passed to GCM as **Additional Authenticated Data (AAD)**. AAD remains visible but is covered by the authentication tag. Thus the header is tied to the ciphertext, and modifications cannot normally go undetected. Magic and version checks may reject invalid data before the authentication check even runs.

Version 1 fixes the KDF algorithm, iteration count and other parameters; they are not separate fields. Future incompatible changes should get a new format version and corresponding reader logic. Other programs could decrypt CRYPT containers if they implemented this documented format and used the correct password. Security comes from the secret key, not from hiding our source code.

## 5. Encryption: exact sequence

### 5.1 Text mode

1. The user selects the Encryption tab, Text mode, enters a string and a password, then clicks Encrypt.
2. `OperationPanel.runOperation()` captures the input and starts a `SwingWorker`.
3. `TextUtils.encryptText` converts the Java string into UTF-8 bytes.
4. `Encryptor.encrypt` creates a fresh salt and IV, derives a 32-byte AES key using `KeyGenerator.generateKey`, and builds the 34-byte header using `CryptFormat.createHeader`.
5. The Java cipher is initialized with `Cipher.ENCRYPT_MODE`, the AES key and `GCMParameterSpec(128, iv)`. The header is supplied using `updateAAD`.
6. `cipher.doFinal(data)` encrypts the plaintext and returns ciphertext plus its tag. The method joins those bytes to the header.
7. `TextUtils` converts the complete container into Base64 so it can be copied or stored in a text file.
8. The Swing worker completes, and `done()` displays the Base64 result in the output field. The user's original input text is unchanged.

The Base64 alphabet is composed of `A–Z`, `a–z`, `0–9`, `+`, `/`, with `=` used for padding when needed. It represents groups of three bytes using four characters. Its encoded length for this project is `4 × ceil((N + 50) / 3)` characters, where N is the UTF-8 byte length, not necessarily the number of characters typed. For `Hello`, N = 5, so the binary container is 55 bytes and the Base64 output has 76 characters. The actual result changes with each encryption due to randomness.

### 5.2 File mode

1. The user selects Encryption, File mode, and chooses a file using Browse.
2. The user enters a password, starts the operation, and chooses a new output filename. By default the suggested name is the original full name plus `.crypt`.
3. `FileUtils.processFile` checks the size and reads the source as raw binary bytes. It accepts any file contents, up to 64 MiB of plaintext.
4. The same `Encryptor.encrypt` method from text mode creates the binary container.
5. `FileUtils.saveNewFile` writes the encrypted bytes to a temporary file and moves it to the chosen destination. There is no Base64 conversion in file mode.
6. The original file remains unchanged and the GUI displays the saved location.

For example, a 1,000-byte file becomes a 1,050-byte `.crypt` file. An image viewer would normally no longer recognize it as the original image; it is encrypted data, not an image with merely a different extension.

## 6. Decryption: exact sequence

### 6.1 Recovering the original key

Suppose the encryption used password `class-demo-123` and generated salt S1. The program computed key K1:

```text
K1 = PBKDF2(class-demo-123, S1, 600000, 256 bits)
```

The container retains S1, but not K1 or the password. During decryption the user enters `class-demo-123`, and the program reads S1 from the header. It computes exactly the same function with the same inputs, obtaining K1 again. Entering another password produces a different candidate key, which will fail GCM authentication with overwhelming probability.

### 6.2 Text mode

1. The user selects Decryption, Text mode, pastes the Base64 container and enters the original password.
2. The Swing worker calls `TextUtils.decryptText`. That method removes ordinary whitespace from the input and decodes Base64 back to bytes.
3. `Decryptor.decrypt` checks the container's length, magic and version via `CryptFormat.validate`.
4. It extracts the stored salt and IV and regenerates the AES key from the entered password.
5. It initializes a cipher in `Cipher.DECRYPT_MODE`, with the regenerated key and stored IV, and supplies the original 34-byte header as AAD.
6. `cipher.doFinal` processes the remaining bytes (ciphertext and tag). It verifies the tag and returns plaintext only if authentication succeeds. If the password is wrong or the data is altered, authentication normally fails with `AEADBadTagException`.
7. `TextUtils` decodes the plaintext bytes as UTF-8. Invalid UTF-8 is rejected. The GUI displays the original text, which the user can copy or save.

### 6.3 File mode

1. Select Decryption, File mode and choose a `.crypt` file (its filename does not have to end in that extension).
2. Enter the original password and choose a new destination filename. The suggested name removes the `.crypt` suffix if present.
3. `FileUtils` reads the raw container bytes. The same `Decryptor.decrypt` routine validates the format, derives the key and authenticates/decrypts the payload.
4. Only after successful decryption does `FileUtils.saveNewFile` write the returned plaintext bytes. No output file is created for a failed password or a rejected authentication tag.
5. The recovered file has the original byte contents. Its name is chosen by the user; timestamps, permissions and other filesystem metadata are not restored.

## 7. Why encrypted output changes every time

Consider encrypting the same input with the same password twice:

| Operation | Password | Salt | IV | Derived key | Output |
|---|---|---|---|---|---|
| First encryption | P | S1 | IV1 | K1 | Container A |
| Second encryption | P | S2 | IV2 | K2 | Container B |
| Decrypt A | P | S1 from A | IV1 from A | K1 | Original input |
| Decrypt B | P | S2 from B | IV2 from B | K2 | Original input |

S1, S2, IV1 and IV2 are independently generated random values (the labels are illustrative, not actual hex values). With overwhelming probability, A and B differ despite encrypting identical data. Both are independently decryptable because each has its own required salt and IV.

## 8. Error handling and data protection

| Situation | Program behaviour |
|---|---|
| Empty password | Rejects the operation; an empty plaintext is allowed. |
| Invalid Base64 | Decoder rejects the malformed text. |
| Missing/truncated header or wrong magic | Container validation rejects it. |
| Unsupported version | Validation rejects it before key derivation. |
| Wrong password or modified authenticated data | GCM normally rejects it; GUI reports wrong password or modified data. |
| Non-UTF-8 plaintext in text mode | Strict decoder rejects it; arbitrary binary content belongs in file mode. |
| Existing output filename | Save refuses to replace it; choose another filename. |
| File larger than supported limit | Size check rejects it. |
| Cancelled file chooser | No encryption/decryption or save is performed. |

An authentication failure does not distinguish an incorrect password from modified encrypted data, because both lead to an invalid tag. The program does not try to return partially decrypted bytes. It never deletes original files. This protects against accidental loss, but it also means encryption does not remove the original plaintext from disk.

## 9. A short classroom demonstration

1. Run `java -jar Crypt.jar`. In Encryption/Text mode, enter `Hello, Java!` and a demonstration password, then click Encrypt.
2. Copy the Base64 output into Decryption/Text mode. Re-enter the same password and click Decrypt. Show that the output is exactly `Hello, Java!`.
3. Return to Encryption and repeat with the same input/password. Compare the output; it should be different. Explain the random salt and IV.
4. Attempt decryption with the wrong password. Show that GCM refuses the result rather than giving random-looking text.
5. In Encryption/File mode, select a small image or PDF and save it as a new `.crypt` file. Decrypt into a different directory or filename, and open the restored file.
6. To prove byte-for-byte equality, run the included tests or compare SHA-256 hashes of the original and recovered files with an operating-system hash utility. Matching hashes are strong evidence of equality; the test suite directly compares byte arrays.

## 10. What this design does and does not guarantee

- AES-GCM provides confidentiality and authentication when used with appropriate keys and nonces. PBKDF2 increases the cost of password guessing, but a weak password can still be guessed offline.
- The custom container is not a new cryptographic algorithm and is not meant to be secret. Its format, version and algorithms are public by design.
- Encryption does not conceal the existence or length of the original contents. The header is visible, and the encrypted byte length reveals the plaintext byte length. The suggested output filename can reveal the original filename/extension.
- There is no master password or recovery mechanism. Losing the original password can mean losing access permanently.
- The app stores files in memory rather than streaming and restricts original files to 64 MiB. The actual memory needed is larger than the file because of extra arrays and provider buffering. The original file should not be modified by another program during processing.
- Java memory clearing is best effort. Plaintext in the GUI, temporary files, operating system clipboard or filesystem can remain accessible. A forced shutdown can leave temporary output files. The save helper is not a secure-delete or crash-proof storage mechanism.
- The project is intended for learning, not a replacement for audited, production encryption software. Tests verify functional behaviour but are not a cryptographic audit.
