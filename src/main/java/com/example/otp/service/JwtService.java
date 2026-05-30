package com.example.otp.service;

import com.example.otp.config.JwtConfig;
import com.example.otp.model.Role;
import com.example.otp.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;

import java.time.Instant;
import java.util.Date;

public final class JwtService {
    public String generateToken(User user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(JwtConfig.getExpirationSeconds());

        return Jwts.builder()
                .subject(String.valueOf(user.id()))
                .claim("userId", user.id())
                .claim("login", user.login())
                .claim("role", user.role().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(JwtConfig.getSecretKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(JwtConfig.getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    public long getUserId(String token) {
        Object userId = parseToken(token).get("userId");

        if (userId instanceof Number value) {
            return value.longValue();
        }

        throw new IllegalArgumentException("JWT userId claim is missing or invalid");
    }

    public Role getRole(String token) {
        return Role.valueOf(parseToken(token).get("role", String.class));
    }
}
