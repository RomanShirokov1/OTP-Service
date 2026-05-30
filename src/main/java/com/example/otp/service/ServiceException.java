package com.example.otp.service;

public final class ServiceException extends RuntimeException {
    private final int statusCode;

    public ServiceException(String message) {
        this(400, message);
    }

    public ServiceException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public static ServiceException badRequest(String message) {
        return new ServiceException(400, message);
    }

    public static ServiceException unauthorized(String message) {
        return new ServiceException(401, message);
    }

    public static ServiceException notFound(String message) {
        return new ServiceException(404, message);
    }

    public static ServiceException conflict(String message) {
        return new ServiceException(409, message);
    }

    public static ServiceException internalServerError(String message) {
        return new ServiceException(500, message);
    }
}
