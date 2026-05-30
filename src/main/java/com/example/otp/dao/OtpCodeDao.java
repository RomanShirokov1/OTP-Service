package com.example.otp.dao;

import com.example.otp.config.DatabaseConfig;
import com.example.otp.model.OtpCode;
import com.example.otp.model.OtpStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

public final class OtpCodeDao {
    public OtpCode createOtpCode(OtpCode otpCode) {
        String sql = """
                INSERT INTO otp_codes (user_id, operation_id, code_hash, status, expires_at)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id, created_at
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, otpCode.userId());
            statement.setString(2, otpCode.operationId());
            statement.setString(3, otpCode.codeHash());
            statement.setString(4, otpCode.status().name());
            statement.setTimestamp(5, Timestamp.valueOf(otpCode.expiresAt()));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new DaoException("Failed to create OTP code: database returned no row", null);
                }

                return new OtpCode(
                        resultSet.getLong("id"),
                        otpCode.userId(),
                        otpCode.operationId(),
                        otpCode.codeHash(),
                        otpCode.status(),
                        resultSet.getTimestamp("created_at").toLocalDateTime(),
                        otpCode.expiresAt()
                );
            }
        } catch (SQLException exception) {
            throw new DaoException("Failed to create OTP code", exception);
        }
    }

    public Optional<OtpCode> findActiveByUserAndOperation(long userId, String operationId) {
        String sql = """
                SELECT *
                FROM otp_codes
                WHERE user_id = ?
                  AND operation_id = ?
                  AND status = 'ACTIVE'
                ORDER BY created_at DESC, id DESC
                LIMIT 1
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapOtpCode(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DaoException("Failed to find active OTP code", exception);
        }
    }

    public int markAsUsed(long id) {
        String sql = """
                UPDATE otp_codes
                SET status = 'USED'
                WHERE id = ?
                  AND status = 'ACTIVE'
                  AND expires_at >= CURRENT_TIMESTAMP
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to mark OTP code as used", exception);
        }
    }

    public int expireActiveByUserAndOperation(long userId, String operationId) {
        String sql = """
                UPDATE otp_codes
                SET status = 'EXPIRED'
                WHERE user_id = ?
                  AND operation_id = ?
                  AND status = 'ACTIVE'
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, operationId);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to expire previous OTP codes", exception);
        }
    }

    public int markAsExpired(long id) {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE id = ? AND status = 'ACTIVE'";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to mark OTP code as expired", exception);
        }
    }

    public int markExpiredCodes() {
        String sql = """
                UPDATE otp_codes
                SET status = 'EXPIRED'
                WHERE status = 'ACTIVE'
                  AND expires_at < CURRENT_TIMESTAMP
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to mark expired OTP codes", exception);
        }
    }

    public int deleteByUserId(long userId) {
        String sql = "DELETE FROM otp_codes WHERE user_id = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DaoException("Failed to delete OTP codes for user", exception);
        }
    }

    private OtpCode mapOtpCode(ResultSet resultSet) throws SQLException {
        return new OtpCode(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getString("operation_id"),
                resultSet.getString("code_hash"),
                OtpStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("created_at").toLocalDateTime(),
                resultSet.getTimestamp("expires_at").toLocalDateTime()
        );
    }
}
