package com.example.otp.security;

import com.example.otp.model.Role;
import com.sun.net.httpserver.HttpExchange;

import java.util.Objects;

public final class SecurityContext {
    private static final String USER_ID_ATTRIBUTE = SecurityContext.class.getName() + ".userId";
    private static final String ROLE_ATTRIBUTE = SecurityContext.class.getName() + ".role";

    private SecurityContext() {
    }

    public static void setAuthenticatedUser(HttpExchange exchange, long userId, Role role) {
        Objects.requireNonNull(exchange).setAttribute(USER_ID_ATTRIBUTE, userId);
        exchange.setAttribute(ROLE_ATTRIBUTE, Objects.requireNonNull(role));
    }

    public static long getUserId(HttpExchange exchange) {
        Object userId = Objects.requireNonNull(exchange).getAttribute(USER_ID_ATTRIBUTE);

        if (userId instanceof Long value) {
            return value;
        }

        throw new IllegalStateException("Request is not authenticated");
    }

    public static Role getRole(HttpExchange exchange) {
        Object role = Objects.requireNonNull(exchange).getAttribute(ROLE_ATTRIBUTE);

        if (role instanceof Role value) {
            return value;
        }

        throw new IllegalStateException("Request is not authenticated");
    }
}
