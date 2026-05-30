package com.example.otp.service;

import com.example.otp.config.SmsConfig;
import com.example.otp.model.User;
import org.jsmpp.bean.Alphabet;
import org.jsmpp.bean.BindType;
import org.jsmpp.bean.ESMClass;
import org.jsmpp.bean.GeneralDataCoding;
import org.jsmpp.bean.NumberingPlanIndicator;
import org.jsmpp.bean.RegisteredDelivery;
import org.jsmpp.bean.SMSCDeliveryReceipt;
import org.jsmpp.bean.TypeOfNumber;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class SmsNotificationService implements NotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(SmsNotificationService.class);

    private final SmsConfig config;

    public SmsNotificationService() {
        this(SmsConfig.load());
    }

    public SmsNotificationService(SmsConfig config) {
        this.config = Objects.requireNonNull(config);
    }

    @Override
    public void sendCode(User user, String code) {
        String destination = requireDestination(user.phone());
        SMPPSession session = new SMPPSession();

        try {
            BindParameter bindParameter = new BindParameter(
                    BindType.BIND_TX,
                    config.systemId(),
                    config.password(),
                    config.systemType(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    config.sourceAddress()
            );
            session.connectAndBind(config.host(), config.port(), bindParameter);
            session.submitShortMessage(
                    config.systemType(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    config.sourceAddress(),
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    destination,
                    new ESMClass(),
                    (byte) 0,
                    (byte) 1,
                    null,
                    null,
                    new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                    (byte) 0,
                    new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                    (byte) 0,
                    ("Your OTP code: " + code).getBytes(StandardCharsets.UTF_8)
            );
            LOGGER.info("OTP code sent by SMS, userId={}", user.id());
        } catch (Exception exception) {
            LOGGER.error("Failed to send OTP code by SMS, userId={}", user.id(), exception);
            throw ServiceException.internalServerError("Failed to send OTP code by SMS");
        } finally {
            session.unbindAndClose();
        }
    }

    private String requireDestination(String destination) {
        if (destination == null || destination.isBlank()) {
            throw new ServiceException("Phone destination is required");
        }

        return destination;
    }
}
