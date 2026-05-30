package com.example.otp.service;

import com.example.otp.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public final class FileNotificationService implements NotificationService {
    private static final Path OUTPUT_FILE = Path.of("otp-codes.txt");

    @Override
    public void sendCode(User user, String code) {
        sendCode(user, "unknown", code, LocalDateTime.now());
    }

    @Override
    public void sendCode(User user, String operationId, String code, LocalDateTime expiresAt) {
        String line = "user=%s, operationId=%s, code=%s, expiresAt=%s%n"
                .formatted(user.login(), operationId, code, expiresAt);

        try {
            Files.writeString(
                    OUTPUT_FILE,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException exception) {
            throw ServiceException.internalServerError("Failed to save OTP code to file");
        }
    }
}
