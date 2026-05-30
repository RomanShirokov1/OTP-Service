package com.example.otp.service;

import com.example.otp.model.User;

import java.time.LocalDateTime;

public interface NotificationService {
    void sendCode(User user, String code);

    default void sendCode(User user, String operationId, String code, LocalDateTime expiresAt) {
        sendCode(user, code);
    }
}
