package com.example.otp.service;

import com.example.otp.dao.UserDao;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public final class AuthService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

    private final UserDao userDao;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public AuthService(UserDao userDao, PasswordService passwordService, JwtService jwtService) {
        this.userDao = Objects.requireNonNull(userDao);
        this.passwordService = Objects.requireNonNull(passwordService);
        this.jwtService = Objects.requireNonNull(jwtService);
    }

    public User register(
            String login,
            String password,
            Role role,
            String email,
            String phone,
            String telegramChatId
    ) {
        validateRegistration(login, password, role);

        if (userDao.findByLogin(login).isPresent()) {
            LOGGER.warn("User registration rejected: login already exists, login={}", login);
            throw ServiceException.conflict("User with this login already exists");
        }

        if (role == Role.ADMIN && userDao.existsAdmin()) {
            LOGGER.warn("Administrator registration rejected: administrator already exists, login={}", login);
            throw ServiceException.conflict("Administrator already exists");
        }

        User user = new User(
                null,
                login,
                passwordService.hash(password),
                role,
                email,
                phone,
                telegramChatId,
                null
        );

        User createdUser = userDao.createUser(user);
        LOGGER.info("User registered, userId={}, login={}, role={}", createdUser.id(), createdUser.login(), createdUser.role());
        return createdUser;
    }

    public String login(String login, String password) {
        requireNotBlank(login, "Login");
        requireNotBlank(password, "Password");

        User user = userDao.findByLogin(login)
                .orElseThrow(() -> {
                    LOGGER.warn("Login failed: user not found, login={}", login);
                    return ServiceException.unauthorized("Invalid login or password");
                });

        if (!passwordService.matches(password, user.passwordHash())) {
            LOGGER.warn("Login failed: invalid password, login={}", login);
            throw ServiceException.unauthorized("Invalid login or password");
        }

        LOGGER.info("Login succeeded, userId={}, login={}", user.id(), user.login());
        return jwtService.generateToken(user);
    }

    private void validateRegistration(String login, String password, Role role) {
        requireNotBlank(login, "Login");
        requireNotBlank(password, "Password");

        if (login.length() > 100) {
            throw new ServiceException("Login must not exceed 100 characters");
        }

        if (role == null) {
            throw new ServiceException("Role is required");
        }
    }

    private void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ServiceException(fieldName + " is required");
        }
    }
}
