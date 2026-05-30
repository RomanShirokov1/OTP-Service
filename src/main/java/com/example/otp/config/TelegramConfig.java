package com.example.otp.config;

import com.example.otp.util.PropertiesUtil;

import java.util.Properties;

public record TelegramConfig(
        String apiUrl,
        String botToken
) {
    public static TelegramConfig load() {
        Properties properties = PropertiesUtil.load("telegram.properties");
        return new TelegramConfig(
                PropertiesUtil.require(properties, "telegram.api.url"),
                PropertiesUtil.require(properties, "telegram.bot.token")
        );
    }
}
