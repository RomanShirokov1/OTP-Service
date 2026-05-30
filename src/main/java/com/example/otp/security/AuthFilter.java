package com.example.otp.security;

import com.example.otp.model.Role;
import com.example.otp.service.JwtService;
import com.example.otp.util.ResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.jsonwebtoken.JwtException;

import java.io.IOException;
import java.util.Objects;

public final class AuthFilter {
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    public AuthFilter(JwtService jwtService) {
        this.jwtService = Objects.requireNonNull(jwtService);
    }

    public HttpHandler authenticate(HttpHandler next) {
        Objects.requireNonNull(next);

        return exchange -> {
            String token = getBearerToken(exchange);
            if (token == null || !jwtService.validateToken(token)) {
                sendError(exchange, 401, "Unauthorized");
                return;
            }

            try {
                SecurityContext.setAuthenticatedUser(
                        exchange,
                        jwtService.getUserId(token),
                        jwtService.getRole(token)
                );
            } catch (JwtException | IllegalArgumentException exception) {
                sendError(exchange, 401, "Unauthorized");
                return;
            }

            next.handle(exchange);
        };
    }

    public HttpHandler requireRole(Role requiredRole, HttpHandler next) {
        Objects.requireNonNull(requiredRole);
        Objects.requireNonNull(next);

        return authenticate(exchange -> {
            if (SecurityContext.getRole(exchange) != requiredRole) {
                sendError(exchange, 403, "Forbidden");
                return;
            }

            next.handle(exchange);
        });
    }

    private String getBearerToken(HttpExchange exchange) {
        String authorization = exchange.getRequestHeaders().getFirst(AUTHORIZATION_HEADER);

        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        ResponseUtil.sendError(exchange, statusCode, message);
    }
}
