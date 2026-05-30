package com.example.otp.dao;

import com.example.otp.config.DatabaseConfig;
import com.example.otp.model.OtpConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public final class OtpConfigDao {
    public Optional<OtpConfig> getConfig() {
        String sql = "SELECT code_length, ttl_seconds FROM otp_config WHERE id = TRUE";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return Optional.empty();
            }

            return Optional.of(new OtpConfig(
                    resultSet.getInt("code_length"),
                    resultSet.getInt("ttl_seconds")
            ));
        } catch (SQLException exception) {
            throw new DaoException("Failed to get OTP configuration", exception);
        }
    }

    public int updateConfig(int codeLength, int ttlSeconds) {
        String sql = """
                INSERT INTO otp_config (id, code_length, ttl_seconds)
                VALUES (TRUE, ?, ?)
                ON CONFLICT (id)
                DO UPDATE SET code_length = EXCLUDED.code_length,
                              ttl_seconds = EXCLUDED.ttl_seconds
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, codeLength);
            statement.setInt(2, ttlSeconds);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to update OTP configuration", exception);
        }
    }
}
