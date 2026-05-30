package com.example.otp.service;

import com.example.otp.config.TelegramConfig;
import com.example.otp.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

public final class TelegramNotificationService implements NotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramNotificationService.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final TelegramConfig config;
    private final HttpClient httpClient;

    public TelegramNotificationService() {
        this(TelegramConfig.load(), HttpClient.newHttpClient());
    }

    public TelegramNotificationService(TelegramConfig config, HttpClient httpClient) {
        this.config = Objects.requireNonNull(config);
        this.httpClient = Objects.requireNonNull(httpClient);
    }

    @Override
    public void sendCode(User user, String code) {
        String destination = requireDestination(user.telegramChatId());
        String message = "Your OTP code is: " + code;
        String url = "%s%s/sendMessage?chat_id=%s&text=%s".formatted(
                config.apiUrl(),
                config.botToken(),
                urlEncode(destination),
                urlEncode(message)
        );
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                LOGGER.error("Telegram API returned a failure response, userId={}, status={}", user.id(), response.statusCode());
                throw ServiceException.internalServerError("Telegram API returned status " + response.statusCode());
            }
            LOGGER.info("OTP code sent by Telegram, userId={}", user.id());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.error("Telegram request was interrupted, userId={}", user.id(), exception);
            throw ServiceException.internalServerError("Telegram request was interrupted");
        } catch (IOException exception) {
            LOGGER.error("Failed to send OTP code by Telegram, userId={}", user.id(), exception);
            throw ServiceException.internalServerError("Failed to send OTP code by Telegram");
        }
    }

    private String requireDestination(String destination) {
        if (destination == null || destination.isBlank()) {
            throw new ServiceException("Telegram chat id is required");
        }

        return destination;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
