package com.example.otp.service;

import com.example.otp.config.EmailConfig;
import com.example.otp.model.User;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public final class EmailNotificationService implements NotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailNotificationService.class);

    private final EmailConfig config;
    private final Session session;

    public EmailNotificationService() {
        this(EmailConfig.load());
    }

    public EmailNotificationService(EmailConfig config) {
        this.config = Objects.requireNonNull(config);
        this.session = Session.getInstance(config.mailProperties(), new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.username(), config.password());
            }
        });
    }

    @Override
    public void sendCode(User user, String code) {
        String destination = requireDestination(user.email(), "Email");

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(config.fromEmail()));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(destination));
            message.setSubject("Your OTP Code");
            message.setText("Your verification code is: " + code);
            Transport.send(message);
            LOGGER.info("OTP code sent by email, userId={}", user.id());
        } catch (MessagingException exception) {
            LOGGER.error("Failed to send OTP code by email, userId={}", user.id(), exception);
            throw ServiceException.internalServerError("Failed to send OTP code by email");
        }
    }

    private String requireDestination(String destination, String destinationName) {
        if (destination == null || destination.isBlank()) {
            throw new ServiceException(destinationName + " destination is required");
        }

        return destination;
    }
}
