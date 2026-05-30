package com.example.otp.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;

public final class JsonUtil {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private JsonUtil() {
    }

    public static <T> T read(InputStream inputStream, Class<T> valueType) throws IOException {
        return OBJECT_MAPPER.readValue(inputStream, valueType);
    }

    public static byte[] writeBytes(Object value) {
        try {
            return OBJECT_MAPPER.writeValueAsBytes(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize JSON response", exception);
        }
    }
}
