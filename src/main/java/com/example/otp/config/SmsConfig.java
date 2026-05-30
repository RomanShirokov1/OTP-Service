package com.example.otp.config;

import com.example.otp.util.PropertiesUtil;

import java.util.Properties;

public record SmsConfig(
        String host,
        int port,
        String systemId,
        String password,
        String systemType,
        String sourceAddress
) {
    public static SmsConfig load() {
        Properties properties = PropertiesUtil.load("sms.properties");
        return new SmsConfig(
                PropertiesUtil.require(properties, "smpp.host"),
                parsePort(PropertiesUtil.require(properties, "smpp.port")),
                PropertiesUtil.require(properties, "smpp.system_id"),
                PropertiesUtil.require(properties, "smpp.password"),
                PropertiesUtil.require(properties, "smpp.system_type"),
                PropertiesUtil.require(properties, "smpp.source_addr")
        );
    }

    private static int parsePort(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("SMPP port must be a number", exception);
        }
    }
}
