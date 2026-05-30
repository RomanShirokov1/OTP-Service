package com.example.otp.api;

import com.example.otp.model.OtpConfig;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import com.example.otp.security.AuthFilter;
import com.example.otp.service.AdminService;
import com.example.otp.service.ServiceException;
import com.example.otp.util.JsonUtil;
import com.example.otp.util.ResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public final class AdminHandler implements HttpHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(AdminHandler.class);

    public static final String BASE_PATH = "/api/admin";
    private static final String OTP_CONFIG_PATH = BASE_PATH + "/otp-config";
    private static final String USERS_PATH = BASE_PATH + "/users";
    private static final String USERS_PREFIX = USERS_PATH + "/";

    private final AdminService adminService;
    private final AuthFilter authFilter;

    public AdminHandler(AdminService adminService, AuthFilter authFilter) {
        this.adminService = Objects.requireNonNull(adminService);
        this.authFilter = Objects.requireNonNull(authFilter);
    }

    public HttpHandler secured() {
        return authFilter.requireRole(Role.ADMIN, this);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath();

            if ("PUT".equals(method) && OTP_CONFIG_PATH.equals(path)) {
                updateOtpConfig(exchange);
                return;
            }

            if ("GET".equals(method) && USERS_PATH.equals(path)) {
                getUsers(exchange);
                return;
            }

            if ("DELETE".equals(method) && path.startsWith(USERS_PREFIX)) {
                deleteUser(exchange, path);
                return;
            }

            if (OTP_CONFIG_PATH.equals(path) || USERS_PATH.equals(path) || path.startsWith(USERS_PREFIX)) {
                ResponseUtil.sendError(exchange, 405, "Method not allowed");
                return;
            }

            ResponseUtil.sendError(exchange, 404, "Not found");
        } catch (ServiceException exception) {
            sendServiceError(exchange, exception);
        } catch (IllegalArgumentException exception) {
            ResponseUtil.sendError(exchange, 400, "Invalid request data");
        } catch (RuntimeException exception) {
            LOGGER.error("Unexpected admin API error", exception);
            ResponseUtil.sendError(exchange, 500, "Internal server error");
        }
    }

    private void updateOtpConfig(HttpExchange exchange) throws IOException {
        UpdateOtpConfigRequest request = readRequest(exchange, UpdateOtpConfigRequest.class);
        OtpConfig config = adminService.updateOtpConfig(request.codeLength(), request.ttlSeconds());
        ResponseUtil.sendJson(exchange, 200, config);
    }

    private void getUsers(HttpExchange exchange) throws IOException {
        List<UserResponse> users = adminService.getAllNonAdminUsers().stream()
                .map(UserResponse::from)
                .toList();
        ResponseUtil.sendJson(exchange, 200, users);
    }

    private void deleteUser(HttpExchange exchange, String path) throws IOException {
        long userId = parseUserId(path.substring(USERS_PREFIX.length()));
        adminService.deleteUser(userId);
        ResponseUtil.sendJson(exchange, 200, new MessageResponse("User deleted"));
    }

    private long parseUserId(String value) {
        if (value.isBlank() || value.contains("/")) {
            throw new ServiceException("Invalid user id");
        }

        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            throw new ServiceException("Invalid user id");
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
            LOGGER.error("Admin API failed", exception);
            ResponseUtil.sendError(exchange, exception.getStatusCode(), "Internal server error");
            return;
        }

        ResponseUtil.sendError(exchange, exception.getStatusCode(), exception.getMessage());
    }

    private record UpdateOtpConfigRequest(int codeLength, int ttlSeconds) {
    }

    private record MessageResponse(String message) {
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
