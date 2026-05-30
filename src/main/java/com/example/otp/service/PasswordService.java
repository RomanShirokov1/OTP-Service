package com.example.otp.service;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordService {
    private static final int LOG_ROUNDS = 12;

    public String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(LOG_ROUNDS));
    }

    public boolean matches(String password, String passwordHash) {
        return BCrypt.checkpw(password, passwordHash);
    }
}
