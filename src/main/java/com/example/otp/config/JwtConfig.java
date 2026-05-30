package com.example.otp.config;

import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Properties;

public final class JwtConfig {
    private static final String CONFIG_FILE = "jwt.properties";
    private static final Properties PROPERTIES = loadProperties();
    private static final SecretKey SECRET_KEY = loadSecretKey();
    private static final long EXPIRATION_SECONDS = loadExpirationSeconds();

    private JwtConfig() {
    }

    public static SecretKey getSecretKey() {
        return SECRET_KEY;
    }

    public static long getExpirationSeconds() {
        return EXPIRATION_SECONDS;
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();

        try (InputStream inputStream = JwtConfig.class.getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {
            if (inputStream == null) {
                throw new IllegalStateException("Configuration file not found: " + CONFIG_FILE);
            }

            properties.load(inputStream);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load configuration file: " + CONFIG_FILE, exception);
        }
    }

    private static SecretKey loadSecretKey() {
        String encodedSecret = getRequiredProperty("jwt.secret");

        try {
            return Keys.hmacShaKeyFor(Base64.getDecoder().decode(encodedSecret));
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("JWT secret must be a valid Base64-encoded HS256 key", exception);
        }
    }

    private static long loadExpirationSeconds() {
        String value = getRequiredProperty("jwt.expiration-seconds");

        try {
            long expirationSeconds = Long.parseLong(value);
            if (expirationSeconds <= 0) {
                throw new IllegalStateException("JWT expiration must be positive");
            }
            return expirationSeconds;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("JWT expiration must be a number", exception);
        }
    }

    private static String getRequiredProperty(String key) {
        String value = PROPERTIES.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required JWT property is missing: " + key);
        }

        return value;
    }
}
