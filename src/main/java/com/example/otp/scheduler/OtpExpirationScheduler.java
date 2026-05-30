package com.example.otp.scheduler;

import com.example.otp.dao.OtpCodeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class OtpExpirationScheduler implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(OtpExpirationScheduler.class);
    private static final long EXPIRATION_CHECK_INTERVAL_SECONDS = 60;

    private final OtpCodeDao otpCodeDao;
    private final ScheduledExecutorService scheduler;
    private final AtomicBoolean started = new AtomicBoolean();

    public OtpExpirationScheduler(OtpCodeDao otpCodeDao) {
        this.otpCodeDao = Objects.requireNonNull(otpCodeDao);
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "otp-expiration-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        if (!started.compareAndSet(false, true)) {
            return;
        }

        scheduler.scheduleAtFixedRate(
                this::markExpiredCodes,
                0,
                EXPIRATION_CHECK_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
        LOGGER.info("OTP expiration scheduler started");
    }

    private void markExpiredCodes() {
        try {
            int updatedCodes = otpCodeDao.markExpiredCodes();
            if (updatedCodes > 0) {
                LOGGER.info("Marked {} OTP codes as expired", updatedCodes);
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Failed to mark expired OTP codes", exception);
        }
    }

    @Override
    public void close() {
        scheduler.shutdown();
        LOGGER.info("OTP expiration scheduler stopped");
    }
}
