package com.sms.signer.util;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Utility class for signing SMS messages using RSA private key.
 * Note: Verification is handled by the Verifier Service which has the public key.
 */
@Component
@Slf4j
public class SignUtil {

    private static final String SIGNING_ALGORITHM = "SHA256withRSA";
    private static final String DIGEST_ALGORITHM = "SHA-256";

    private PrivateKey globalPrivateKey;

    /**
     * Initialize the private key when the component is created.
     * Only the private key is needed for signing.
     */
    @PostConstruct
    public void initializeKeys() {
        try {
            this.globalPrivateKey = loadPrivateKey();
            log.info("RSA private key initialized successfully for signing");
        } catch (Exception e) {
            log.error("Failed to initialize private key", e);
            throw new RuntimeException("Could not initialize signing key", e);
        }
    }

    /**
     * Signs a protobuf message using RS256 algorithm with the private key.
     *
     * @param message The protobuf message to sign
     * @return Base64 encoded signature
     */
    public String signMessage(com.google.protobuf.Message message) throws Exception {
        if (globalPrivateKey == null) {
            throw new IllegalStateException("Private key not initialized");
        }

        // Convert message to canonical binary representation
        byte[] messageBytes = message.toByteArray();

        // Compute digest using SHA-256
        MessageDigest digester = MessageDigest.getInstance(DIGEST_ALGORITHM);
        byte[] hashedMessage = digester.digest(messageBytes);

        log.debug("Message bytes length: {}, Hash length: {}", messageBytes.length, hashedMessage.length);

        // Sign the digest using RS256 (SHA256withRSA)
        Signature signature = Signature.getInstance(SIGNING_ALGORITHM);
        signature.initSign(globalPrivateKey);
        signature.update(hashedMessage);

        byte[] signatureBytes = signature.sign();

        // Return Base64 encoded signature
        String encodedSignature = Base64.getEncoder().encodeToString(signatureBytes);
        log.debug("Generated signature length: {}", encodedSignature.length());

        return encodedSignature;
    }

    /**
     * Loads the private key from the classpath.
     *
     * @return The loaded private key
     * @throws Exception if the key cannot be loaded
     */
    private PrivateKey loadPrivateKey() throws Exception {
        try (InputStream privateKeyStream = getClass().getClassLoader().getResourceAsStream("keys/private_key.pkcs8")) {
            if (privateKeyStream == null) {
                throw new RuntimeException("Private key file not found in classpath: keys/private_key.pkcs8");
            }
            String pemContent = new String(privateKeyStream.readAllBytes(), StandardCharsets.UTF_8);
            String privateKeyPEM = pemContent
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyPEM);
            PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");

            return keyFactory.generatePrivate(privateKeySpec);
        }
    }

    /**
     * Converts key to Base64 for logging/debugging.
     *
     * @param key The key to convert
     * @return Base64 encoded key
     */
    public String keyToBase64(Key key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }
}
