package com.api.email_service.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

public final class EncryptedOAuth2AuthorizedClientService implements OAuth2AuthorizedClientService {
    private static final Logger log = LoggerFactory.getLogger(EncryptedOAuth2AuthorizedClientService.class);
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final String FORMAT_PREFIX = "v1:";
    private final OAuth2AuthorizedClientService jdbcDelegate;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public EncryptedOAuth2AuthorizedClientService(
            JdbcTemplate jdbcTemplate,
            ClientRegistrationRepository registrations,
            String encodedKey) {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("GOOGLE_TOKEN_ENCRYPTION_KEY must be Base64-encoded 32 bytes", exception);
        }
        if (keyBytes.length != 32) {
            throw new IllegalArgumentException("GOOGLE_TOKEN_ENCRYPTION_KEY must decode to exactly 32 bytes");
        }
        this.key = new SecretKeySpec(keyBytes, "AES");
        this.jdbcDelegate = new org.springframework.security.oauth2.client.JdbcOAuth2AuthorizedClientService(
                jdbcTemplate, registrations);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String registrationId, String principalName) {
        OAuth2AuthorizedClient stored = jdbcDelegate.loadAuthorizedClient(registrationId, principalName);
        if (stored == null) return null;

        try {
            OAuth2AccessToken storedAccess = stored.getAccessToken();
            OAuth2AccessToken access = new OAuth2AccessToken(
                    storedAccess.getTokenType(),
                    decrypt(storedAccess.getTokenValue()),
                    storedAccess.getIssuedAt(),
                    storedAccess.getExpiresAt(),
                    storedAccess.getScopes());

            OAuth2RefreshToken refresh = stored.getRefreshToken() == null ? null : new OAuth2RefreshToken(
                    decrypt(stored.getRefreshToken().getTokenValue()),
                    stored.getRefreshToken().getIssuedAt());

            return (T) new OAuth2AuthorizedClient(
                    stored.getClientRegistration(), stored.getPrincipalName(), access, refresh);
        } catch (MalformedStoredOAuthTokenException exception) {
            // Old/plaintext/corrupt token rows cannot be used safely. Remove only this Google principal's row.
            jdbcDelegate.removeAuthorizedClient(registrationId, principalName);
            log.warn("Removed malformed persisted OAuth token for registration {}; reconnect Gmail to continue",
                    registrationId);
            return null;
        }
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication principal) {
        OAuth2AccessToken sourceAccess = client.getAccessToken();
        OAuth2AccessToken encryptedAccess = new OAuth2AccessToken(
                sourceAccess.getTokenType(),
                encrypt(sourceAccess.getTokenValue()),
                sourceAccess.getIssuedAt(),
                sourceAccess.getExpiresAt(),
                sourceAccess.getScopes());
        OAuth2RefreshToken encryptedRefresh = client.getRefreshToken() == null ? null : new OAuth2RefreshToken(
                encrypt(client.getRefreshToken().getTokenValue()),
                client.getRefreshToken().getIssuedAt());
        jdbcDelegate.saveAuthorizedClient(
                new OAuth2AuthorizedClient(client.getClientRegistration(), client.getPrincipalName(),
                        encryptedAccess, encryptedRefresh),
                principal);
    }

    @Override
    public void removeAuthorizedClient(String registrationId, String principalName) {
        jdbcDelegate.removeAuthorizedClient(registrationId, principalName);
    }

    private String encrypt(String plainText) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return FORMAT_PREFIX + Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array());
        } catch (Exception exception) {
            throw new IllegalStateException("Could not encrypt OAuth token", exception);
        }
    }

    private String decrypt(String storedValue) {
        String encodedValue = storedValue;
        if (storedValue != null && storedValue.startsWith(FORMAT_PREFIX)) {
            encodedValue = storedValue.substring(FORMAT_PREFIX.length());
        }

        final byte[] packed;
        try {
            packed = Base64.getDecoder().decode(encodedValue);
        } catch (IllegalArgumentException exception) {
            throw new MalformedStoredOAuthTokenException(exception);
        }
        if (packed.length <= IV_BYTES) {
            throw new MalformedStoredOAuthTokenException();
        }

        try {
            ByteBuffer buffer = ByteBuffer.wrap(packed);
            byte[] iv = new byte[IV_BYTES];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            // A valid encrypted value with the wrong key is not deleted; the key must be restored.
            throw new IllegalStateException("Could not decrypt stored OAuth token; verify the configured encryption key",
                    exception);
        }
    }

    private static final class MalformedStoredOAuthTokenException extends RuntimeException {
        private MalformedStoredOAuthTokenException() {
            super("Stored OAuth token is not in the expected encrypted format");
        }

        private MalformedStoredOAuthTokenException(Throwable cause) {
            super("Stored OAuth token is not in the expected encrypted format", cause);
        }
    }
}
