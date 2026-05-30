package com.example.otp.dao;

import com.example.otp.config.DatabaseConfig;
import com.example.otp.model.Role;
import com.example.otp.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserDao {
    public User createUser(User user) {
        String sql = """
                INSERT INTO users (login, password_hash, role, email, phone, telegram_chat_id)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id, created_at
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.login());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.role().name());
            statement.setString(4, user.email());
            statement.setString(5, user.phone());
            statement.setString(6, user.telegramChatId());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new DaoException("Failed to create user: database returned no row", null);
                }

                return new User(
                        resultSet.getLong("id"),
                        user.login(),
                        user.passwordHash(),
                        user.role(),
                        user.email(),
                        user.phone(),
                        user.telegramChatId(),
                        resultSet.getTimestamp("created_at").toLocalDateTime()
                );
            }
        } catch (SQLException exception) {
            throw new DaoException("Failed to create user", exception);
        }
    }

    public Optional<User> findByLogin(String login) {
        String sql = "SELECT * FROM users WHERE login = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapUser(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DaoException("Failed to find user by login", exception);
        }
    }

    public Optional<User> findById(long id) {
        String sql = "SELECT * FROM users WHERE id = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapUser(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DaoException("Failed to find user by id", exception);
        }
    }

    public boolean existsAdmin() {
        String sql = "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN')";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() && resultSet.getBoolean(1);
        } catch (SQLException exception) {
            throw new DaoException("Failed to check whether an administrator exists", exception);
        }
    }

    public List<User> findAllNonAdmins() {
        String sql = "SELECT * FROM users WHERE role <> 'ADMIN' ORDER BY id";
        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }

            return users;
        } catch (SQLException exception) {
            throw new DaoException("Failed to find non-admin users", exception);
        }
    }

    public int deleteUserById(long id) {
        String sql = "DELETE FROM users WHERE id = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to delete user", exception);
        }
    }

    private User mapUser(ResultSet resultSet) throws SQLException {
        return new User(
                resultSet.getLong("id"),
                resultSet.getString("login"),
                resultSet.getString("password_hash"),
                Role.valueOf(resultSet.getString("role")),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getString("telegram_chat_id"),
                resultSet.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
