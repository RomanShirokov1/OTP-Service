package com.example.otp.model;

public record OtpConfig(
        int codeLength,
        int ttlSeconds
) {
}
