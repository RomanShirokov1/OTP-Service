package com.example.otp.util;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public final class ResponseUtil {
    private static final String JSON_CONTENT_TYPE = "application/json; charset=UTF-8";

    private ResponseUtil() {
    }

    public static void sendJson(HttpExchange exchange, int statusCode, Object body) throws IOException {
        byte[] responseBody = JsonUtil.writeBytes(body);
        exchange.getResponseHeaders().set("Content-Type", JSON_CONTENT_TYPE);
        exchange.sendResponseHeaders(statusCode, responseBody.length);
        exchange.getResponseBody().write(responseBody);
        exchange.close();
    }

    public static void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        sendJson(exchange, statusCode, new ErrorResponse(message));
    }

    private record ErrorResponse(String error) {
    }
}
