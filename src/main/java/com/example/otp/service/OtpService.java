package com.example.otp.service;

import com.example.otp.dao.OtpCodeDao;
import com.example.otp.dao.OtpConfigDao;
import com.example.otp.dao.UserDao;
import com.example.otp.model.NotificationChannel;
import com.example.otp.model.OtpCode;
import com.example.otp.model.OtpConfig;
import com.example.otp.model.OtpStatus;
import com.example.otp.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

public final class OtpService {
    private static final Logger LOGGER = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;
    private final OtpCodeDao otpCodeDao;
    private final PasswordService passwordService;
    private final Map<NotificationChannel, NotificationService> notificationServices;

    public OtpService(
            UserDao userDao,
            OtpConfigDao otpConfigDao,
            OtpCodeDao otpCodeDao,
            PasswordService passwordService,
            EmailNotificationService emailNotificationService,
            SmsNotificationService smsNotificationService,
            TelegramNotificationService telegramNotificationService,
            FileNotificationService fileNotificationService
    ) {
        this.userDao = Objects.requireNonNull(userDao);
        this.otpConfigDao = Objects.requireNonNull(otpConfigDao);
        this.otpCodeDao = Objects.requireNonNull(otpCodeDao);
        this.passwordService = Objects.requireNonNull(passwordService);
        this.notificationServices = Map.of(
                NotificationChannel.EMAIL, Objects.requireNonNull(emailNotificationService),
                NotificationChannel.SMS, Objects.requireNonNull(smsNotificationService),
                NotificationChannel.TELEGRAM, Objects.requireNonNull(telegramNotificationService),
                NotificationChannel.FILE, Objects.requireNonNull(fileNotificationService)
        );
    }

    public void generateCode(long userId, String operationId, NotificationChannel channel) {
        requireNotBlank(operationId, "Operation id");
        if (channel == null) {
            throw new ServiceException("Notification channel is required");
        }

        User user = userDao.findById(userId)
                .orElseThrow(() -> ServiceException.notFound("User not found"));
        OtpConfig config = otpConfigDao.getConfig()
                .orElseThrow(() -> ServiceException.internalServerError("OTP configuration not found"));
        String code = generateNumericCode(config.codeLength());
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(config.ttlSeconds());

        otpCodeDao.expireActiveByUserAndOperation(userId, operationId);
        OtpCode otpCode = otpCodeDao.createOtpCode(new OtpCode(
                null,
                userId,
                operationId,
                passwordService.hash(code),
                OtpStatus.ACTIVE,
                null,
                expiresAt
        ));

        try {
            notificationServices.get(channel).sendCode(user, operationId, code, expiresAt);
            LOGGER.info(
                    "OTP code generated and sent, otpId={}, userId={}, operationId={}, channel={}, expiresAt={}",
                    otpCode.id(),
                    userId,
                    operationId,
                    channel,
                    expiresAt
            );
        } catch (RuntimeException exception) {
            otpCodeDao.markAsExpired(otpCode.id());
            LOGGER.error(
                    "OTP delivery failed, otpId={}, userId={}, operationId={}, channel={}",
                    otpCode.id(),
                    userId,
                    operationId,
                    channel,
                    exception
            );
            throw exception;
        }
    }

    public void validateCode(long userId, String operationId, String code) {
        requireNotBlank(operationId, "Operation id");
        requireNotBlank(code, "OTP code");

        OtpCode otpCode = otpCodeDao.findActiveByUserAndOperation(userId, operationId)
                .orElseThrow(() -> new ServiceException("Active OTP code not found"));

        if (otpCode.expiresAt().isBefore(LocalDateTime.now())) {
            otpCodeDao.markAsExpired(otpCode.id());
            LOGGER.warn("OTP validation failed: code expired, otpId={}, userId={}, operationId={}", otpCode.id(), userId, operationId);
            throw new ServiceException("OTP code has expired");
        }

        if (!passwordService.matches(code, otpCode.codeHash())) {
            LOGGER.warn("OTP validation failed: invalid code, otpId={}, userId={}, operationId={}", otpCode.id(), userId, operationId);
            throw new ServiceException("Invalid OTP code");
        }

        if (otpCodeDao.markAsUsed(otpCode.id()) == 0) {
            LOGGER.warn("OTP validation failed: code no longer active, otpId={}, userId={}, operationId={}", otpCode.id(), userId, operationId);
            throw new ServiceException("OTP code is no longer active");
        }

        LOGGER.info("OTP code validated, otpId={}, userId={}, operationId={}", otpCode.id(), userId, operationId);
    }

    private String generateNumericCode(int length) {
        StringBuilder code = new StringBuilder(length);

        for (int index = 0; index < length; index++) {
            code.append(SECURE_RANDOM.nextInt(10));
        }

        return code.toString();
    }

    private void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ServiceException(fieldName + " is required");
        }

        if (value.length() > 255) {
            throw new ServiceException(fieldName + " must not exceed 255 characters");
        }
    }
}
