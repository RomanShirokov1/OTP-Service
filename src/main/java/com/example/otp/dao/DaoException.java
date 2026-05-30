package com.example.otp.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DaoException extends RuntimeException {
    private static final Logger LOGGER = LoggerFactory.getLogger(DaoException.class);

    public DaoException(String message, Throwable cause) {
        super(message, cause);
        LOGGER.error(message, cause);
    }
}
