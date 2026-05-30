package com.example.otp.api;

import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.service.AuthService;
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

public final class AuthHandler implements HttpHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthHandler.class);

    public static final String BASE_PATH = "/api/auth";
    private static final String REGISTER_PATH = BASE_PATH + "/register";
    private static final String LOGIN_PATH = BASE_PATH + "/login";

    private final AuthService authService;

    public AuthHandler(AuthService authService) {
        this.authService = Objects.requireNonNull(authService);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            ResponseUtil.sendError(exchange, 405, "Method not allowed");
            return;
        }

        try {
            switch (exchange.getRequestURI().getPath()) {
                case REGISTER_PATH -> register(exchange);
                case LOGIN_PATH -> login(exchange);
                default -> ResponseUtil.sendError(exchange, 404, "Not found");
            }
        } catch (ServiceException exception) {
            sendServiceError(exchange, exception);
        } catch (IllegalArgumentException exception) {
            ResponseUtil.sendError(exchange, 400, "Invalid request data");
        } catch (RuntimeException exception) {
            LOGGER.error("Unexpected auth API error", exception);
            ResponseUtil.sendError(exchange, 500, "Internal server error");
        }
    }

    private void register(HttpExchange exchange) throws IOException {
        RegisterRequest request = readRequest(exchange, RegisterRequest.class);
        Role role = parseRole(request.role());
        User user = authService.register(
                request.login(),
                request.password(),
                role,
                request.email(),
                request.phone(),
                request.telegramChatId()
        );

        ResponseUtil.sendJson(exchange, 201, UserResponse.from(user));
    }

    private void login(HttpExchange exchange) throws IOException {
        LoginRequest request = readRequest(exchange, LoginRequest.class);
        String token = authService.login(request.login(), request.password());
        ResponseUtil.sendJson(exchange, 200, new LoginResponse(token));
    }

    private <T> T readRequest(HttpExchange exchange, Class<T> requestType) {
        try {
            return JsonUtil.read(exchange.getRequestBody(), requestType);
        } catch (IOException exception) {
            throw new ServiceException("Invalid JSON body");
        }
    }

    private Role parseRole(String role) {
        if (role == null) {
            throw new ServiceException("Role is required");
        }

        try {
            return Role.valueOf(role.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ServiceException("Role must be ADMIN or USER");
        }
    }

    private void sendServiceError(HttpExchange exchange, ServiceException exception) throws IOException {
        if (exception.getStatusCode() >= 500) {
            LOGGER.error("Auth API failed", exception);
            ResponseUtil.sendError(exchange, exception.getStatusCode(), "Internal server error");
            return;
        }

        ResponseUtil.sendError(exchange, exception.getStatusCode(), exception.getMessage());
    }

    private record RegisterRequest(
            String login,
            String password,
            String role,
            String email,
            String phone,
            String telegramChatId
    ) {
    }

    private record LoginRequest(String login, String password) {
    }

    private record LoginResponse(String token) {
    }

    private record UserResponse(
            Long id,
            String login,
            Role role,
            String email,
            String phone,
            String telegramChatId
    ) {
        private static UserResponse from(User user) {
            return new UserResponse(
                    user.id(),
                    user.login(),
                    user.role(),
                    user.email(),
                    user.phone(),
                    user.telegramChatId()
            );
        }
    }
}
