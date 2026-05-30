package com.example.otp.config;

import com.example.otp.util.PropertiesUtil;

import java.util.Properties;

public record EmailConfig(
        String username,
        String password,
        String fromEmail,
        Properties mailProperties
) {
    public static EmailConfig load() {
        Properties properties = PropertiesUtil.load("email.properties");
        return new EmailConfig(
                PropertiesUtil.require(properties, "email.username"),
                PropertiesUtil.require(properties, "email.password"),
                PropertiesUtil.require(properties, "email.from"),
                properties
        );
    }
}
