package com.secureapi.scanner.crypto;

import com.secureapi.scanner.config.ScannerProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * AES-256-GCM encryption for target-account passwords and static tokens stored in the database.
 * The key is derived (SHA-256) from {@code scanner.crypto.secret}; changing it makes existing
 * stored credentials unreadable.
 */
@Component
public class SecretCipher {

	private static final String PREFIX = "v1:";
	private static final int IV_BYTES = 12;
	private static final int TAG_BITS = 128;
	private static final int MIN_SECRET_BYTES = 32;

	private final SecretKey key;
	private final SecureRandom random = new SecureRandom();

	public SecretCipher(ScannerProperties properties) {
		String secret = properties.crypto().secret();
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
			throw new IllegalStateException(
					"scanner.crypto.secret (SCANNER_ENCRYPTION_KEY) must be at least " + MIN_SECRET_BYTES + " bytes");
		}
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
			this.key = new SecretKeySpec(digest, "AES");
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("AES key derivation failed", ex);
		}
	}

	public String encrypt(String plaintext) {
		if (plaintext == null) {
			return null;
		}
		try {
			byte[] iv = new byte[IV_BYTES];
			random.nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
			byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
			byte[] out = new byte[iv.length + ciphertext.length];
			System.arraycopy(iv, 0, out, 0, iv.length);
			System.arraycopy(ciphertext, 0, out, iv.length, ciphertext.length);
			return PREFIX + Base64.getEncoder().encodeToString(out);
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Encryption failed", ex);
		}
	}

	public String decrypt(String encoded) {
		if (encoded == null) {
			return null;
		}
		if (!encoded.startsWith(PREFIX)) {
			throw new IllegalStateException("Unsupported ciphertext format");
		}
		try {
			byte[] in = Base64.getDecoder().decode(encoded.substring(PREFIX.length()));
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, in, 0, IV_BYTES));
			byte[] plaintext = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
			return new String(plaintext, StandardCharsets.UTF_8);
		}
		catch (GeneralSecurityException | IllegalArgumentException ex) {
			throw new IllegalStateException("Stored credential could not be decrypted (wrong SCANNER_ENCRYPTION_KEY?)",
					ex);
		}
	}
}
