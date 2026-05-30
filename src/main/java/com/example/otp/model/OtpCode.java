package com.example.otp.model;

import java.time.LocalDateTime;

public record OtpCode(
        Long id,
        long userId,
        String operationId,
        String codeHash,
        OtpStatus status,
        LocalDateTime createdAt,
        LocalDateTime expiresAt
) {
}
