package com.example.otp.api;

import com.example.otp.model.NotificationChannel;
import com.example.otp.model.Role;
import com.example.otp.security.AuthFilter;
import com.example.otp.security.SecurityContext;
import com.example.otp.service.OtpService;
import com.example.otp.service.ServiceException;
import com.example.otp.util.JsonUtil;
import com.example.otp.util.ResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;

public final class UserOtpHandler implements HttpHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(UserOtpHandler.class);

    public static final String BASE_PATH = "/api/user/otp";
    private static final String GENERATE_PATH = BASE_PATH + "/generate";
    private static final String VALIDATE_PATH = BASE_PATH + "/validate";

    private final OtpService otpService;
    private final AuthFilter authFilter;

    public UserOtpHandler(OtpService otpService, AuthFilter authFilter) {
        this.otpService = Objects.requireNonNull(otpService);
        this.authFilter = Objects.requireNonNull(authFilter);
    }

    public HttpHandler secured() {
        return authFilter.requireRole(Role.USER, this);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
            String path = exchange.getRequestURI().getPath();

            if ("POST".equals(method) && GENERATE_PATH.equals(path)) {
                generate(exchange);
                return;
            }

            if ("POST".equals(method) && VALIDATE_PATH.equals(path)) {
                validate(exchange);
                return;
            }

            if (GENERATE_PATH.equals(path) || VALIDATE_PATH.equals(path)) {
                ResponseUtil.sendError(exchange, 405, "Method not allowed");
                return;
            }

            ResponseUtil.sendError(exchange, 404, "Not found");
        } catch (ServiceException exception) {
            sendServiceError(exchange, exception);
        } catch (IllegalArgumentException exception) {
            ResponseUtil.sendError(exchange, 400, "Invalid request data");
        } catch (RuntimeException exception) {
            LOGGER.error("Unexpected user OTP API error", exception);
            ResponseUtil.sendError(exchange, 500, "Internal server error");
        }
    }

    private void generate(HttpExchange exchange) throws IOException {
        GenerateOtpRequest request = readRequest(exchange, GenerateOtpRequest.class);
        otpService.generateCode(
                SecurityContext.getUserId(exchange),
                request.operationId(),
                parseChannel(request.channel())
        );
        ResponseUtil.sendJson(exchange, 201, new MessageResponse("OTP code generated"));
    }

    private void validate(HttpExchange exchange) throws IOException {
        ValidateOtpRequest request = readRequest(exchange, ValidateOtpRequest.class);
        otpService.validateCode(
                SecurityContext.getUserId(exchange),
                request.operationId(),
                request.code()
        );
        ResponseUtil.sendJson(exchange, 200, new MessageResponse("OTP code validated"));
    }

    private NotificationChannel parseChannel(String channel) {
        if (channel == null) {
            throw new ServiceException("Notification channel is required");
        }

        try {
            return NotificationChannel.valueOf(channel.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ServiceException("Notification channel must be EMAIL, SMS, TELEGRAM or FILE");
        }
    }

    private <T> T readRequest(HttpExchange exchange, Class<T> requestType) {
        try {
            return JsonUtil.read(exchange.getRequestBody(), requestType);
        } catch (IOException exception) {
            throw new ServiceException("Invalid JSON body");
        }
    }

    private void sendServiceError(HttpExchange exchange, ServiceException exception) throws IOException {
        if (exception.getStatusCode() >= 500) {
            LOGGER.error("User OTP API failed", exception);
            ResponseUtil.sendError(exchange, exception.getStatusCode(), "Internal server error");
            return;
        }

        ResponseUtil.sendError(exchange, exception.getStatusCode(), exception.getMessage());
    }

    private record GenerateOtpRequest(String operationId, String channel) {
    }

    private record ValidateOtpRequest(String operationId, String code) {
    }

    private record MessageResponse(String message) {
    }
}
