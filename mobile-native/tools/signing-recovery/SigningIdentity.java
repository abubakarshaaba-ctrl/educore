import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.Certificate;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Properties;

/** Validates a certificate and proves that the associated signing key works. */
public class SigningIdentity {
    private static class CheckFailure extends Exception {
        CheckFailure(String message) { super(message); }
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (CheckFailure error) {
            System.err.println("Signing validation failed: " + error.getMessage());
            System.exit(2);
        } catch (Exception error) {
            // Some provider errors can contain input data. Keep the report generic.
            System.err.println("Signing validation failed (" + error.getClass().getSimpleName()
                    + "). No credentials were printed.");
            System.exit(2);
        }
    }

    private static void run(String[] args) throws Exception {
        if (args.length != 3 || !args[2].matches("[0-9A-F]{64}")) {
            throw new CheckFailure("Invalid validation arguments.");
        }
        boolean preparing = args[0].equals("prepare");
        if (!preparing && !args[0].equals("verify")) {
            throw new CheckFailure("Unknown validation mode.");
        }
        Path propertiesPath = Path.of(args[1]).toAbsolutePath().normalize();
        Properties properties = new Properties();
        if (preparing) {
            properties.setProperty("storeFile", "educore-release.jks");
            properties.setProperty("storePassword", requiredEnv("KEYSTORE_STORE_PASSWORD"));
            properties.setProperty("keyAlias", requiredEnv("KEYSTORE_KEY_ALIAS"));
            properties.setProperty("keyPassword", requiredEnv("KEYSTORE_KEY_PASSWORD"));
        } else {
            try (InputStream input = Files.newInputStream(propertiesPath)) {
                properties.load(input);
            }
        }
        if (!"educore-release.jks".equals(properties.getProperty("storeFile"))) {
            throw new CheckFailure("Unexpected keystore filename.");
        }
        String alias = properties.getProperty("keyAlias");
        if (!"educore".equals(alias)) {
            throw new CheckFailure("The release alias must be educore.");
        }
        char[] storePassword = requiredProperty(properties, "storePassword").toCharArray();
        char[] keyPassword = requiredProperty(properties, "keyPassword").toCharArray();
        try {
            Path storePath = propertiesPath.getParent().resolve("educore-release.jks");
            KeyStore store = KeyStore.getInstance(storePath.toFile(), storePassword);
            Certificate certificate = store.getCertificate(alias);
            if (certificate == null || !store.isKeyEntry(alias)) {
                throw new CheckFailure("The expected key entry is missing.");
            }
            String fingerprint = HexFormat.of().withUpperCase().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded()));
            if (!fingerprint.equals(args[2])) {
                throw new CheckFailure("The certificate does not match the expected release identity.");
            }
            Key key = store.getKey(alias, keyPassword);
            if (!(key instanceof PrivateKey)) {
                throw new CheckFailure("The associated private key could not be unlocked.");
            }
            String signatureAlgorithm = switch (key.getAlgorithm()) {
                case "RSA" -> "SHA256withRSA";
                case "EC" -> "SHA256withECDSA";
                case "DSA" -> "SHA256withDSA";
                case "Ed25519", "EdDSA" -> "Ed25519";
                default -> throw new CheckFailure("Unsupported private-key algorithm.");
            };
            byte[] challenge = new byte[64];
            new SecureRandom().nextBytes(challenge);
            Signature signature = Signature.getInstance(signatureAlgorithm);
            signature.initSign((PrivateKey) key);
            signature.update(challenge);
            byte[] proof = signature.sign();
            signature.initVerify(certificate.getPublicKey());
            signature.update(challenge);
            if (!signature.verify(proof)) {
                throw new CheckFailure("The private key does not match the certificate.");
            }
            if (preparing) {
                // Properties.store preserves escaping and Unicode exactly as Gradle reads it.
                try (OutputStream output = Files.newOutputStream(propertiesPath)) {
                    properties.store(output, "EduCore production signing - keep private");
                }
            }
            System.out.println("Signing certificate SHA-256: " + fingerprint);
            System.out.println("Alias: educore");
            System.out.println("Private-key sign/verify proof: passed.");
        } finally {
            Arrays.fill(storePassword, '\0');
            Arrays.fill(keyPassword, '\0');
        }
    }

    private static String requiredEnv(String name) throws CheckFailure {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) {
            throw new CheckFailure("A required signing environment variable is empty.");
        }
        return value;
    }

    private static String requiredProperty(Properties properties, String name) throws CheckFailure {
        String value = properties.getProperty(name);
        if (value == null || value.isEmpty()) {
            throw new CheckFailure("A required signing property is empty.");
        }
        return value;
    }
}
