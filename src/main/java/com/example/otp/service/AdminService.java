package com.example.otp.service;

import com.example.otp.dao.OtpConfigDao;
import com.example.otp.dao.UserDao;
import com.example.otp.model.OtpConfig;
import com.example.otp.model.User;

import java.util.List;
import java.util.Objects;

public final class AdminService {
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;

    public AdminService(UserDao userDao, OtpConfigDao otpConfigDao) {
        this.userDao = Objects.requireNonNull(userDao);
        this.otpConfigDao = Objects.requireNonNull(otpConfigDao);
    }

    public OtpConfig updateOtpConfig(int codeLength, int ttlSeconds) {
        if (codeLength < 4 || codeLength > 10) {
            throw new ServiceException("OTP code length must be between 4 and 10");
        }

        if (ttlSeconds <= 0) {
            throw new ServiceException("OTP TTL must be positive");
        }

        otpConfigDao.updateConfig(codeLength, ttlSeconds);
        return new OtpConfig(codeLength, ttlSeconds);
    }

    public List<User> getAllNonAdminUsers() {
        return userDao.findAllNonAdmins();
    }

    public void deleteUser(long id) {
        if (id <= 0) {
            throw new ServiceException("User id must be positive");
        }

        if (userDao.deleteUserById(id) == 0) {
            throw ServiceException.notFound("User not found");
        }
    }
}
